package com.talkspace.app.groupes;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import com.talkspace.app.core.db.TalkSpaceDatabase;
import com.talkspace.app.core.db.UtilisateurDao;
import com.talkspace.app.core.modele.Conversation;
import com.talkspace.app.core.modele.Membre;
import com.talkspace.app.core.modele.Message;

import java.util.ArrayList;
import java.util.List;

/**
 * Groupes et rôles. Les droits sont vérifiés ici et pas seulement dans l'interface :
 * chaque action d'administration renvoie false si son auteure n'est pas administratrice.
 */
public class GroupeDao {

    private final TalkSpaceDatabase base;

    public GroupeDao(TalkSpaceDatabase base) {
        this.base = base;
    }

    public GroupeDao(Context context) {
        this(TalkSpaceDatabase.get(context));
    }

    public long creer(String titre, String description, long moi, List<Long> membres) {
        SQLiteDatabase db = base.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues v = new ContentValues();
            v.put("type", Conversation.GROUPE);
            v.put("titre", titre.trim());
            v.put("description", description.trim());
            v.put("cree_le", System.currentTimeMillis());
            long id = db.insertOrThrow("conversation", null, v);
            inserer(db, id, moi, Membre.ADMIN);
            for (long m : membres) {
                if (m != moi) inserer(db, id, m, Membre.MEMBRE);
            }
            annoncer(db, id, moi, prenom(db, moi) + " a créé le groupe");
            db.setTransactionSuccessful();
            return id;
        } finally {
            db.endTransaction();
        }
    }

    public boolean modifier(long groupe, long moi, String titre, String description) {
        SQLiteDatabase db = base.getWritableDatabase();
        if (!estAdmin(db, groupe, moi)) return false;
        ContentValues v = new ContentValues();
        v.put("titre", titre.trim());
        v.put("description", description.trim());
        db.update("conversation", v, "id = ? AND type = 'GROUPE'", new String[]{String.valueOf(groupe)});
        annoncer(db, groupe, moi, prenom(db, moi) + " a modifié les informations du groupe");
        return true;
    }

    public List<Membre> membres(long groupe) {
        List<Membre> liste = new ArrayList<>();
        try (Cursor c = base.getReadableDatabase().rawQuery(
                "SELECT u.*, p.role FROM participant p JOIN utilisateur u ON u.id = p.utilisateur_id "
                        + "WHERE p.conversation_id = ? ORDER BY p.role, u.prenom COLLATE NOCASE",
                new String[]{String.valueOf(groupe)})) {
            while (c.moveToNext()) {
                liste.add(new Membre(UtilisateurDao.lire(c), c.getString(c.getColumnIndexOrThrow("role"))));
            }
        }
        return liste;
    }

    public boolean ajouter(long groupe, long moi, List<Long> nouveaux) {
        SQLiteDatabase db = base.getWritableDatabase();
        if (!estAdmin(db, groupe, moi)) return false;
        db.beginTransaction();
        try {
            for (long u : nouveaux) {
                if (inserer(db, groupe, u, Membre.MEMBRE)) {
                    annoncer(db, groupe, moi, prenom(db, moi) + " a ajouté " + prenom(db, u));
                }
            }
            db.setTransactionSuccessful();
            return true;
        } finally {
            db.endTransaction();
        }
    }

    public boolean retirer(long groupe, long moi, long cible) {
        SQLiteDatabase db = base.getWritableDatabase();
        if (moi == cible || !estAdmin(db, groupe, moi)) return false;
        if (enlever(db, groupe, cible) == 0) return false;
        annoncer(db, groupe, moi, prenom(db, moi) + " a retiré " + prenom(db, cible));
        return true;
    }

    public boolean definirRole(long groupe, long moi, long cible, String role) {
        SQLiteDatabase db = base.getWritableDatabase();
        if (moi == cible || !estAdmin(db, groupe, moi)) return false;
        ContentValues v = new ContentValues();
        v.put("role", role);
        if (db.update("participant", v, "conversation_id = ? AND utilisateur_id = ?",
                new String[]{String.valueOf(groupe), String.valueOf(cible)}) == 0) return false;
        annoncer(db, groupe, moi, prenom(db, cible)
                + (Membre.ADMIN.equals(role) ? " administre maintenant le groupe" : " n'administre plus le groupe"));
        return true;
    }

    /**
     * Quitte le groupe. Si personne ne l'administre plus, la plus ancienne membre prend le relais ;
     * s'il est vide, il est supprimé.
     */
    public void quitter(long groupe, long moi) {
        SQLiteDatabase db = base.getWritableDatabase();
        db.beginTransaction();
        try {
            if (enlever(db, groupe, moi) > 0) {
                String g = String.valueOf(groupe);
                long reste = DatabaseUtils.longForQuery(db,
                        "SELECT COUNT(*) FROM participant WHERE conversation_id = ?", new String[]{g});
                if (reste == 0) {
                    db.delete("conversation", "id = ?", new String[]{g});
                } else {
                    annoncer(db, groupe, moi, prenom(db, moi) + " a quitté le groupe");
                    db.execSQL("UPDATE participant SET role = 'ADMIN' WHERE conversation_id = ? "
                                    + "AND NOT EXISTS (SELECT 1 FROM participant a WHERE a.conversation_id = ? AND a.role = 'ADMIN') "
                                    + "AND utilisateur_id = (SELECT b.utilisateur_id FROM participant b "
                                    + "WHERE b.conversation_id = ? ORDER BY b.ajoute_le, b.rowid LIMIT 1)",
                            new Object[]{groupe, groupe, groupe});
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private static boolean estAdmin(SQLiteDatabase db, long groupe, long user) {
        return DatabaseUtils.longForQuery(db, "SELECT COUNT(*) FROM participant p "
                        + "JOIN conversation c ON c.id = p.conversation_id AND c.type = 'GROUPE' "
                        + "WHERE p.conversation_id = ? AND p.utilisateur_id = ? AND p.role = 'ADMIN'",
                new String[]{String.valueOf(groupe), String.valueOf(user)}) > 0;
    }

    private static boolean inserer(SQLiteDatabase db, long groupe, long user, String role) {
        ContentValues v = new ContentValues();
        v.put("conversation_id", groupe);
        v.put("utilisateur_id", user);
        v.put("role", role);
        v.put("ajoute_le", System.currentTimeMillis());
        // Une nouvelle membre peut lire l'historique, sans qu'il compte comme non lu.
        v.put("dernier_lu_id", DatabaseUtils.longForQuery(db,
                "SELECT COALESCE(MAX(id), 0) FROM message WHERE conversation_id = ?",
                new String[]{String.valueOf(groupe)}));
        return db.insertWithOnConflict("participant", null, v, SQLiteDatabase.CONFLICT_IGNORE) != -1;
    }

    private static int enlever(SQLiteDatabase db, long groupe, long user) {
        return db.delete("participant", "conversation_id = ? AND utilisateur_id = ?",
                new String[]{String.valueOf(groupe), String.valueOf(user)});
    }

    private static void annoncer(SQLiteDatabase db, long groupe, long auteur, String texte) {
        ContentValues v = new ContentValues();
        v.put("conversation_id", groupe);
        v.put("expediteur_id", auteur);
        v.put("type", Message.SYSTEME);
        v.put("contenu", texte);
        v.put("horodatage", System.currentTimeMillis());
        db.insertOrThrow("message", null, v);
    }

    private static String prenom(SQLiteDatabase db, long user) {
        return DatabaseUtils.stringForQuery(db, "SELECT prenom FROM utilisateur WHERE id = ?",
                new String[]{String.valueOf(user)});
    }
}
