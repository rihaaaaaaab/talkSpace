package com.talkspace.app.accueil;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.talkspace.app.core.db.TalkSpaceDatabase;
import com.talkspace.app.core.modele.Conversation;
import com.talkspace.app.core.modele.Message;
import com.talkspace.app.core.util.Textes;

import java.util.ArrayList;
import java.util.List;

/** Liste des discussions et préférences propres à chaque participante. */
public class ConversationDao {

    public enum Filtre { TOUTES, NON_LUES, PRIVEES, GROUPES, ARCHIVEES }

    private static final String SELECTION =
            "SELECT c.id, c.type, c.titre, c.description, c.photo_uri, c.cree_le, "
                    + "p.role, p.epingle, p.archive, p.muet, p.brouillon, "
                    + "u.id AS autre_id, u.prenom AS autre_prenom, u.nom AS autre_nom, u.photo_uri AS autre_photo, "
                    + "m.id AS m_id, m.type AS m_type, m.contenu AS m_contenu, m.supprime AS m_supprime, "
                    + "m.horodatage AS m_date, m.expediteur_id AS m_auteur, e.prenom AS m_prenom, "
                    + "(SELECT COUNT(*) FROM message n WHERE n.conversation_id = c.id "
                    + "AND n.id > MAX(p.dernier_lu_id, p.masque_avant_id) AND n.expediteur_id <> p.utilisateur_id "
                    + "AND n.supprime = 0 AND n.type <> 'SYSTEME') AS non_lus "
                    + "FROM participant p JOIN conversation c ON c.id = p.conversation_id "
                    + "LEFT JOIN participant p2 ON c.type = 'PRIVE' AND p2.conversation_id = c.id "
                    + "AND p2.utilisateur_id <> p.utilisateur_id "
                    + "LEFT JOIN utilisateur u ON u.id = p2.utilisateur_id "
                    + "LEFT JOIN message m ON m.id = (SELECT MAX(x.id) FROM message x "
                    + "WHERE x.conversation_id = c.id AND x.id > p.masque_avant_id) "
                    + "LEFT JOIN utilisateur e ON e.id = m.expediteur_id "
                    + "WHERE p.utilisateur_id = ? ";

    private final TalkSpaceDatabase base;

    public ConversationDao(TalkSpaceDatabase base) {
        this.base = base;
    }

    public ConversationDao(Context context) {
        this(TalkSpaceDatabase.get(context));
    }

    /** Épinglées d'abord, puis par activité la plus récente. */
    public List<Conversation> lister(long moi, Filtre filtre, String recherche) {
        List<Conversation> liste = new ArrayList<>();
        try (Cursor c = base.getReadableDatabase().rawQuery(SELECTION
                        + "AND (c.type = 'GROUPE' OR m.id IS NOT NULL OR p.brouillon <> '') "
                        + "ORDER BY p.epingle DESC, COALESCE(m.horodatage, c.cree_le) DESC",
                new String[]{String.valueOf(moi)})) {
            while (c.moveToNext()) {
                Conversation conv = lire(c, moi);
                if (correspond(conv, filtre)
                        && Textes.contient(conv.titre + " " + conv.apercu, recherche)) {
                    liste.add(conv);
                }
            }
        }
        return liste;
    }

    private static boolean correspond(Conversation c, Filtre f) {
        if (f == Filtre.ARCHIVEES) return c.archivee;
        if (c.archivee) return false;
        switch (f) {
            case NON_LUES: return c.nonLus > 0;
            case PRIVEES: return !c.estGroupe();
            case GROUPES: return c.estGroupe();
            default: return true;
        }
    }

    /** @return la discussion, ou null si cette personne n'en fait pas (ou plus) partie. */
    public Conversation parId(long id, long moi) {
        try (Cursor c = base.getReadableDatabase().rawQuery(SELECTION + "AND c.id = ?",
                new String[]{String.valueOf(moi), String.valueOf(id)})) {
            return c.moveToFirst() ? lire(c, moi) : null;
        }
    }

    /** Nombre de discussions non archivées contenant au moins un message non lu. */
    public int nombreNonLues(long moi) {
        return lister(moi, Filtre.NON_LUES, "").size();
    }

    public long ouvrirPrivee(long moi, long autre) {
        if (moi == autre) throw new IllegalArgumentException("Discussion avec soi-même");
        String cle = Math.min(moi, autre) + "-" + Math.max(moi, autre);
        SQLiteDatabase db = base.getWritableDatabase();
        try (Cursor c = db.rawQuery("SELECT id FROM conversation WHERE paire_cle = ?", new String[]{cle})) {
            if (c.moveToFirst()) return c.getLong(0);
        }
        long maintenant = System.currentTimeMillis();
        db.beginTransaction();
        try {
            ContentValues v = new ContentValues();
            v.put("type", Conversation.PRIVE);
            v.put("paire_cle", cle);
            v.put("cree_le", maintenant);
            long id = db.insertOrThrow("conversation", null, v);
            for (long u : new long[]{moi, autre}) {
                ContentValues p = new ContentValues();
                p.put("conversation_id", id);
                p.put("utilisateur_id", u);
                p.put("ajoute_le", maintenant);
                db.insertOrThrow("participant", null, p);
            }
            db.setTransactionSuccessful();
            return id;
        } finally {
            db.endTransaction();
        }
    }

    public void epingler(long id, long moi, boolean oui) {
        majour(id, moi, "epingle", oui);
    }

    public void archiver(long id, long moi, boolean oui) {
        majour(id, moi, "archive", oui);
    }

    public void rendreMuette(long id, long moi, boolean oui) {
        majour(id, moi, "muet", oui);
    }

    public void enregistrerBrouillon(long id, long moi, String texte) {
        ContentValues v = new ContentValues();
        v.put("brouillon", texte);
        ecrire(id, moi, v);
    }

    /** Efface l'historique pour cette personne seulement ; les autres gardent leurs messages. */
    public void supprimerPourMoi(long id, long moi) {
        base.getWritableDatabase().execSQL("UPDATE participant SET masque_avant_id = "
                        + "COALESCE((SELECT MAX(id) FROM message WHERE conversation_id = ?), 0), "
                        + "brouillon = '', epingle = 0 WHERE conversation_id = ? AND utilisateur_id = ?",
                new Object[]{id, id, moi});
    }

    private void majour(long id, long moi, String colonne, boolean valeur) {
        ContentValues v = new ContentValues();
        v.put(colonne, valeur ? 1 : 0);
        ecrire(id, moi, v);
    }

    private void ecrire(long id, long moi, ContentValues v) {
        base.getWritableDatabase().update("participant", v,
                "conversation_id = ? AND utilisateur_id = ?",
                new String[]{String.valueOf(id), String.valueOf(moi)});
    }

    private static Conversation lire(Cursor c, long moi) {
        Conversation r = new Conversation();
        r.id = c.getLong(c.getColumnIndexOrThrow("id"));
        r.type = c.getString(c.getColumnIndexOrThrow("type"));
        r.titre = c.getString(c.getColumnIndexOrThrow("titre"));
        r.description = c.getString(c.getColumnIndexOrThrow("description"));
        r.photoUri = c.getString(c.getColumnIndexOrThrow("photo_uri"));
        r.admin = "ADMIN".equals(c.getString(c.getColumnIndexOrThrow("role")));
        r.epinglee = c.getInt(c.getColumnIndexOrThrow("epingle")) == 1;
        r.archivee = c.getInt(c.getColumnIndexOrThrow("archive")) == 1;
        r.muette = c.getInt(c.getColumnIndexOrThrow("muet")) == 1;
        r.brouillon = c.getString(c.getColumnIndexOrThrow("brouillon"));
        r.nonLus = c.getInt(c.getColumnIndexOrThrow("non_lus"));
        if (!r.estGroupe()) {
            r.autreId = c.getLong(c.getColumnIndexOrThrow("autre_id"));
            r.titre = (c.getString(c.getColumnIndexOrThrow("autre_prenom")) + " "
                    + c.getString(c.getColumnIndexOrThrow("autre_nom"))).trim();
            r.photoUri = c.getString(c.getColumnIndexOrThrow("autre_photo"));
        }
        r.dernierHorodatage = c.getLong(c.getColumnIndexOrThrow("cree_le"));
        if (!c.isNull(c.getColumnIndexOrThrow("m_id"))) {
            r.dernierHorodatage = c.getLong(c.getColumnIndexOrThrow("m_date"));
            String type = c.getString(c.getColumnIndexOrThrow("m_type"));
            String texte = Message.apercu(type, c.getString(c.getColumnIndexOrThrow("m_contenu")),
                    c.getInt(c.getColumnIndexOrThrow("m_supprime")) == 1);
            if (Message.SYSTEME.equals(type)) {
                r.apercu = texte;
            } else if (c.getLong(c.getColumnIndexOrThrow("m_auteur")) == moi) {
                r.apercu = "Vous : " + texte;
            } else if (r.estGroupe()) {
                r.apercu = c.getString(c.getColumnIndexOrThrow("m_prenom")) + " : " + texte;
            } else {
                r.apercu = texte;
            }
        }
        return r;
    }
}
