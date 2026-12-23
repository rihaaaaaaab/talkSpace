package com.talkspace.app.auth;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.talkspace.app.core.db.TalkSpaceDatabase;
import com.talkspace.app.core.db.UtilisateurDao;
import com.talkspace.app.core.modele.Utilisateur;
import com.talkspace.app.core.util.Textes;

import java.util.Locale;

/** Inscription, connexion et changement de mot de passe. */
public class CompteDao {

    private final TalkSpaceDatabase base;

    public CompteDao(TalkSpaceDatabase base) {
        this.base = base;
    }

    public CompteDao(Context context) {
        this(TalkSpaceDatabase.get(context));
    }

    /** @return l'identifiant créé, ou -1 si l'e-mail est déjà utilisé. */
    public long inscrire(String nom, String prenom, String email, String motDePasse,
                         String question, String reponse) {
        ContentValues v = new ContentValues();
        v.put("nom", nom.trim());
        v.put("prenom", prenom.trim());
        v.put("email", cle(email));
        v.put("mot_de_passe", MotDePasse.hacher(motDePasse));
        v.put("question_secrete", question);
        v.put("reponse_secrete", MotDePasse.hacher(Textes.normaliser(reponse)));
        v.put("derniere_activite", System.currentTimeMillis());
        return base.getWritableDatabase().insertWithOnConflict(
                "utilisateur", null, v, SQLiteDatabase.CONFLICT_IGNORE);
    }

    /** @return le compte, ou null si l'e-mail ou le mot de passe est incorrect. */
    public Utilisateur authentifier(String email, String motDePasse) {
        try (Cursor c = base.getReadableDatabase().rawQuery(
                "SELECT * FROM utilisateur WHERE email = ?", new String[]{cle(email)})) {
            if (!c.moveToFirst()) return null;
            String stocke = c.getString(c.getColumnIndexOrThrow("mot_de_passe"));
            if (!MotDePasse.verifier(motDePasse, stocke)) return null;
            Utilisateur u = UtilisateurDao.lire(c);
            if (MotDePasse.estAncienFormat(stocke)) enregistrer(u.id, motDePasse);
            return u;
        }
    }

    /** @return la question secrète, ou null si le compte n'existe pas ou n'en a pas. */
    public String question(String email) {
        String q = champ("question_secrete", "email", cle(email));
        return q == null || q.isEmpty() ? null : q;
    }

    public boolean reinitialiser(String email, String reponse, String nouveau) {
        String attendu = champ("reponse_secrete", "email", cle(email));
        if (attendu == null || !MotDePasse.verifier(Textes.normaliser(reponse), attendu)) return false;
        enregistrer(Long.parseLong(champ("id", "email", cle(email))), nouveau);
        return true;
    }

    public boolean changerMotDePasse(long id, String ancien, String nouveau) {
        if (!motDePasseCorrect(id, ancien)) return false;
        enregistrer(id, nouveau);
        return true;
    }

    public boolean definirQuestion(long id, String motDePasse, String question, String reponse) {
        if (!motDePasseCorrect(id, motDePasse)) return false;
        ContentValues v = new ContentValues();
        v.put("question_secrete", question);
        v.put("reponse_secrete", MotDePasse.hacher(Textes.normaliser(reponse)));
        majour(id, v);
        return true;
    }

    private boolean motDePasseCorrect(long id, String motDePasse) {
        return MotDePasse.verifier(motDePasse, champ("mot_de_passe", "id", String.valueOf(id)));
    }

    private void enregistrer(long id, String motDePasse) {
        ContentValues v = new ContentValues();
        v.put("mot_de_passe", MotDePasse.hacher(motDePasse));
        majour(id, v);
    }

    private void majour(long id, ContentValues v) {
        base.getWritableDatabase().update("utilisateur", v, "id = ?", new String[]{String.valueOf(id)});
    }

    /** colonne et cle sont des constantes du code, jamais une saisie. */
    private String champ(String colonne, String cle, String valeur) {
        try (Cursor c = base.getReadableDatabase().rawQuery(
                "SELECT " + colonne + " FROM utilisateur WHERE " + cle + " = ?", new String[]{valeur})) {
            return c.moveToFirst() ? c.getString(0) : null;
        }
    }

    private static String cle(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
