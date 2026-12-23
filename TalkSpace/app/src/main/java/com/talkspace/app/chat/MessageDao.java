package com.talkspace.app.chat;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import com.talkspace.app.core.db.TalkSpaceDatabase;
import com.talkspace.app.core.modele.Message;
import com.talkspace.app.core.modele.OptionSondage;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Messages, réactions, favoris et accusés de lecture. */
public class MessageDao {

    /** Premier « ? » : l'utilisatrice, pour savoir si le message est dans ses favoris. */
    private static final String SELECTION =
            "SELECT m.*, u.prenom, u.nom, r.type AS r_type, r.contenu AS r_contenu, "
                    + "r.supprime AS r_supprime, ru.prenom AS r_prenom, "
                    + "EXISTS (SELECT 1 FROM favori f WHERE f.message_id = m.id AND f.utilisateur_id = ?) AS favori, "
                    + "(EXISTS (SELECT 1 FROM participant a WHERE a.conversation_id = m.conversation_id "
                    + "AND a.utilisateur_id <> m.expediteur_id) "
                    + "AND NOT EXISTS (SELECT 1 FROM participant a WHERE a.conversation_id = m.conversation_id "
                    + "AND a.utilisateur_id <> m.expediteur_id AND a.dernier_lu_id < m.id)) AS lu "
                    + "FROM message m JOIN utilisateur u ON u.id = m.expediteur_id "
                    + "LEFT JOIN message r ON r.id = m.reponse_a_id "
                    + "LEFT JOIN utilisateur ru ON ru.id = r.expediteur_id ";

    private final TalkSpaceDatabase base;

    public MessageDao(TalkSpaceDatabase base) {
        this.base = base;
    }

    public MessageDao(Context context) {
        this(TalkSpaceDatabase.get(context));
    }

    /** Tous les messages visibles par cette personne, du plus ancien au plus récent. */
    public List<Message> charger(long conversation, long moi) {
        SQLiteDatabase db = base.getReadableDatabase();
        Map<Long, Message> parId = new LinkedHashMap<>();
        String conv = String.valueOf(conversation);
        String user = String.valueOf(moi);
        try (Cursor c = db.rawQuery(SELECTION
                        + "JOIN participant p ON p.conversation_id = m.conversation_id AND p.utilisateur_id = ? "
                        + "WHERE m.conversation_id = ? AND m.id > p.masque_avant_id ORDER BY m.id",
                new String[]{user, user, conv})) {
            while (c.moveToNext()) {
                Message m = lire(c);
                parId.put(m.id, m);
            }
        }
        // Une seule requête pour toutes les réactions, au lieu d'une par message.
        try (Cursor c = db.rawQuery("SELECT r.message_id, r.emoji, COUNT(*), "
                + "MAX(r.utilisateur_id = ?) FROM reaction r JOIN message m ON m.id = r.message_id "
                + "WHERE m.conversation_id = ? GROUP BY r.message_id, r.emoji "
                + "ORDER BY COUNT(*) DESC, r.emoji", new String[]{user, conv})) {
            while (c.moveToNext()) {
                Message m = parId.get(c.getLong(0));
                if (m == null) continue;
                m.reactions.put(c.getString(1), c.getInt(2));
                if (c.getInt(3) == 1) m.maReaction = c.getString(1);
            }
        }
        try (Cursor c = db.rawQuery("SELECT o.message_id, o.id, o.libelle, COUNT(v.utilisateur_id), "
                + "COALESCE(MAX(v.utilisateur_id = ?), 0) FROM sondage_option o "
                + "JOIN message m ON m.id = o.message_id LEFT JOIN sondage_vote v ON v.option_id = o.id "
                + "WHERE m.conversation_id = ? GROUP BY o.id ORDER BY o.id", new String[]{user, conv})) {
            while (c.moveToNext()) {
                Message m = parId.get(c.getLong(0));
                if (m != null) {
                    m.options.add(new OptionSondage(c.getLong(1), c.getString(2), c.getInt(3), c.getInt(4) == 1));
                }
            }
        }
        return new ArrayList<>(parId.values());
    }

    /**
     * Enregistre un message.
     *
     * @param reponseA identifiant du message cité, ou -1
     * @return l'identifiant créé, ou -1 si l'expéditrice ne fait pas partie de la discussion
     */
    public long envoyer(long conversation, long moi, String type, String contenu,
                        String mediaUri, long reponseA) {
        SQLiteDatabase db = base.getWritableDatabase();
        if (!participe(db, conversation, moi)) return -1;
        db.beginTransaction();
        try {
            ContentValues v = new ContentValues();
            v.put("conversation_id", conversation);
            v.put("expediteur_id", moi);
            v.put("type", type);
            v.put("contenu", contenu);
            v.put("media_uri", mediaUri == null ? "" : mediaUri);
            v.put("horodatage", System.currentTimeMillis());
            if (reponseA > 0) v.put("reponse_a_id", reponseA);
            long id = db.insertOrThrow("message", null, v);
            db.execSQL("UPDATE participant SET dernier_lu_id = ? WHERE conversation_id = ? AND utilisateur_id = ?",
                    new Object[]{id, conversation, moi});
            // Un nouveau message fait ressortir la discussion des archives, sauf si elle est en sourdine.
            db.execSQL("UPDATE participant SET archive = 0 WHERE conversation_id = ? AND muet = 0",
                    new Object[]{conversation});
            db.setTransactionSuccessful();
            return id;
        } finally {
            db.endTransaction();
        }
    }

    public boolean modifier(long message, long moi, String contenu) {
        ContentValues v = new ContentValues();
        v.put("contenu", contenu.trim());
        v.put("modifie", 1);
        return base.getWritableDatabase().update("message", v,
                "id = ? AND expediteur_id = ? AND type = 'TEXTE' AND supprime = 0",
                new String[]{String.valueOf(message), String.valueOf(moi)}) > 0;
    }

    /**
     * Supprime un message pour tout le monde. Réservé à son auteure, ou à une administratrice du groupe.
     *
     * @return null si l'action est refusée, sinon l'adresse du fichier devenu inutile ("" s'il n'y en a pas)
     */
    public String supprimer(long message, long moi) {
        SQLiteDatabase db = base.getWritableDatabase();
        String id = String.valueOf(message);
        String media;
        try (Cursor c = db.rawQuery("SELECT m.media_uri FROM message m JOIN participant p "
                        + "ON p.conversation_id = m.conversation_id AND p.utilisateur_id = ? "
                        + "WHERE m.id = ? AND m.supprime = 0 AND m.type <> 'SYSTEME' "
                        + "AND (m.expediteur_id = p.utilisateur_id OR p.role = 'ADMIN')",
                new String[]{String.valueOf(moi), id})) {
            if (!c.moveToFirst()) return null;
            media = c.getString(0);
        }
        db.beginTransaction();
        try {
            ContentValues v = new ContentValues();
            v.put("supprime", 1);
            v.put("contenu", "");
            v.put("media_uri", "");
            db.update("message", v, "id = ?", new String[]{id});
            for (String table : new String[]{"reaction", "favori", "sondage_option"}) {
                db.delete(table, "message_id = ?", new String[]{id});
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        // Le même fichier peut avoir été transféré dans une autre discussion.
        return DatabaseUtils.longForQuery(db, "SELECT COUNT(*) FROM message WHERE media_uri = ?",
                new String[]{media}) == 0 ? media : "";
    }

    public void marquerLue(long conversation, long moi) {
        base.getWritableDatabase().execSQL("UPDATE participant SET dernier_lu_id = MAX(dernier_lu_id, "
                        + "COALESCE((SELECT MAX(id) FROM message WHERE conversation_id = ?), 0)) "
                        + "WHERE conversation_id = ? AND utilisateur_id = ?",
                new Object[]{conversation, conversation, moi});
    }

    /** Ajoute ou remplace la réaction ; la même réaction une seconde fois la retire. */
    public void reagir(long message, long moi, String emoji) {
        SQLiteDatabase db = base.getWritableDatabase();
        int retiree = db.delete("reaction", "message_id = ? AND utilisateur_id = ? AND emoji = ?",
                new String[]{String.valueOf(message), String.valueOf(moi), emoji});
        if (retiree > 0) return;
        ContentValues v = new ContentValues();
        v.put("message_id", message);
        v.put("utilisateur_id", moi);
        v.put("emoji", emoji);
        db.insertWithOnConflict("reaction", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void basculerFavori(long message, long moi) {
        SQLiteDatabase db = base.getWritableDatabase();
        if (db.delete("favori", "message_id = ? AND utilisateur_id = ?",
                new String[]{String.valueOf(message), String.valueOf(moi)}) > 0) return;
        ContentValues v = new ContentValues();
        v.put("message_id", message);
        v.put("utilisateur_id", moi);
        db.insertOrThrow("favori", null, v);
    }

    /** Favoris des discussions dont la personne fait toujours partie, les plus récents d'abord. */
    public List<Message> favoris(long moi) {
        List<Message> liste = new ArrayList<>();
        String u = String.valueOf(moi);
        try (Cursor c = base.getReadableDatabase().rawQuery(SELECTION
                + "JOIN favori fa ON fa.message_id = m.id AND fa.utilisateur_id = ? "
                + "JOIN participant p ON p.conversation_id = m.conversation_id AND p.utilisateur_id = fa.utilisateur_id "
                + "WHERE m.id > p.masque_avant_id ORDER BY m.id DESC", new String[]{u, u})) {
            while (c.moveToNext()) liste.add(lire(c));
        }
        return liste;
    }

    private static boolean participe(SQLiteDatabase db, long conversation, long moi) {
        return DatabaseUtils.longForQuery(db,
                "SELECT COUNT(*) FROM participant WHERE conversation_id = ? AND utilisateur_id = ?",
                new String[]{String.valueOf(conversation), String.valueOf(moi)}) > 0;
    }

    private static Message lire(Cursor c) {
        Message m = new Message();
        m.id = c.getLong(c.getColumnIndexOrThrow("id"));
        m.conversationId = c.getLong(c.getColumnIndexOrThrow("conversation_id"));
        m.expediteurId = c.getLong(c.getColumnIndexOrThrow("expediteur_id"));
        m.expediteurNom = (c.getString(c.getColumnIndexOrThrow("prenom")) + " "
                + c.getString(c.getColumnIndexOrThrow("nom"))).trim();
        m.type = c.getString(c.getColumnIndexOrThrow("type"));
        m.contenu = c.getString(c.getColumnIndexOrThrow("contenu"));
        m.mediaUri = c.getString(c.getColumnIndexOrThrow("media_uri"));
        m.horodatage = c.getLong(c.getColumnIndexOrThrow("horodatage"));
        m.modifie = c.getInt(c.getColumnIndexOrThrow("modifie")) == 1;
        m.supprime = c.getInt(c.getColumnIndexOrThrow("supprime")) == 1;
        m.favori = c.getInt(c.getColumnIndexOrThrow("favori")) == 1;
        m.lu = c.getInt(c.getColumnIndexOrThrow("lu")) == 1;
        if (!c.isNull(c.getColumnIndexOrThrow("r_type"))) {
            m.reponseId = c.getLong(c.getColumnIndexOrThrow("reponse_a_id"));
            m.reponseAuteur = c.getString(c.getColumnIndexOrThrow("r_prenom"));
            m.reponseExtrait = Message.apercu(c.getString(c.getColumnIndexOrThrow("r_type")),
                    c.getString(c.getColumnIndexOrThrow("r_contenu")),
                    c.getInt(c.getColumnIndexOrThrow("r_supprime")) == 1);
        }
        return m;
    }
}
