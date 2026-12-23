package com.talkspace.app.core.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.talkspace.app.core.modele.Utilisateur;
import com.talkspace.app.core.util.Textes;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Lecture et mise à jour des profils. L'authentification est dans CompteDao. */
public class UtilisateurDao {

    private final TalkSpaceDatabase base;

    public UtilisateurDao(TalkSpaceDatabase base) {
        this.base = base;
    }

    public UtilisateurDao(Context context) {
        this(TalkSpaceDatabase.get(context));
    }

    public Utilisateur parId(long id) {
        try (Cursor c = base.getReadableDatabase().rawQuery(
                "SELECT * FROM utilisateur WHERE id = ?", new String[]{String.valueOf(id)})) {
            return c.moveToFirst() ? lire(c) : null;
        }
    }

    /** Tous les comptes sauf celui de l'utilisatrice, filtrés sans tenir compte des accents. */
    public List<Utilisateur> rechercher(String texte, long sauf) {
        List<Utilisateur> liste = new ArrayList<>();
        try (Cursor c = base.getReadableDatabase().rawQuery(
                "SELECT * FROM utilisateur WHERE id <> ? ORDER BY prenom COLLATE NOCASE, nom COLLATE NOCASE",
                new String[]{String.valueOf(sauf)})) {
            while (c.moveToNext()) {
                Utilisateur u = lire(c);
                if (Textes.contient(u.nomComplet() + " " + u.email, texte)) liste.add(u);
            }
        }
        return liste;
    }

    public void modifierProfil(long id, String nom, String prenom, String bio, String statut,
                               String dateNaissance, String photoUri) {
        ContentValues v = new ContentValues();
        v.put("nom", nom.trim());
        v.put("prenom", prenom.trim());
        v.put("bio", bio.trim());
        v.put("statut", statut);
        v.put("date_naissance", dateNaissance);
        v.put("photo_uri", photoUri);
        majour(id, v);
    }

    public void definirActiviteVisible(long id, boolean visible) {
        ContentValues v = new ContentValues();
        v.put("activite_visible", visible ? 1 : 0);
        majour(id, v);
    }

    public void noterActivite(long id) {
        ContentValues v = new ContentValues();
        v.put("derniere_activite", System.currentTimeMillis());
        majour(id, v);
    }

    /** Ajoute un contact fictif ; le mot de passe "!" ne correspond à aucune saisie possible. */
    public boolean ajouterContactDemo(String prenom, String nom, String email, String bio) {
        ContentValues v = new ContentValues();
        v.put("prenom", prenom);
        v.put("nom", nom);
        v.put("email", email.trim().toLowerCase(Locale.ROOT));
        v.put("mot_de_passe", "!");
        v.put("bio", bio);
        v.put("est_demo", 1);
        return base.getWritableDatabase().insertWithOnConflict(
                "utilisateur", null, v, SQLiteDatabase.CONFLICT_IGNORE) > 0;
    }

    /** Discussions, messages envoyés, groupes, favoris. */
    public int[] statistiques(long id) {
        String u = String.valueOf(id);
        return new int[]{
                compter("SELECT COUNT(*) FROM participant WHERE utilisateur_id = ?", u),
                compter("SELECT COUNT(*) FROM message WHERE expediteur_id = ? AND type <> 'SYSTEME' AND supprime = 0", u),
                compter("SELECT COUNT(*) FROM participant p JOIN conversation c ON c.id = p.conversation_id "
                        + "WHERE p.utilisateur_id = ? AND c.type = 'GROUPE'", u),
                compter("SELECT COUNT(*) FROM favori WHERE utilisateur_id = ?", u)
        };
    }

    private int compter(String sql, String arg) {
        try (Cursor c = base.getReadableDatabase().rawQuery(sql, new String[]{arg})) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    private void majour(long id, ContentValues v) {
        base.getWritableDatabase().update("utilisateur", v, "id = ?", new String[]{String.valueOf(id)});
    }

    /** Convertit la ligne courante d'un curseur contenant toutes les colonnes de utilisateur. */
    public static Utilisateur lire(Cursor c) {
        return new Utilisateur(
                c.getLong(c.getColumnIndexOrThrow("id")),
                c.getString(c.getColumnIndexOrThrow("nom")),
                c.getString(c.getColumnIndexOrThrow("prenom")),
                c.getString(c.getColumnIndexOrThrow("email")),
                c.getString(c.getColumnIndexOrThrow("bio")),
                c.getString(c.getColumnIndexOrThrow("statut")),
                c.getString(c.getColumnIndexOrThrow("date_naissance")),
                c.getString(c.getColumnIndexOrThrow("photo_uri")),
                c.getInt(c.getColumnIndexOrThrow("activite_visible")) == 1,
                c.getLong(c.getColumnIndexOrThrow("derniere_activite")),
                c.getInt(c.getColumnIndexOrThrow("est_demo")) == 1);
    }
}
