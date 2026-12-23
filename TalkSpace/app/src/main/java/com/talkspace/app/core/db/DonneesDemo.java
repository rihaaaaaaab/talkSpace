package com.talkspace.app.core.db;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.talkspace.app.auth.MotDePasse;
import com.talkspace.app.core.modele.Conversation;
import com.talkspace.app.core.modele.Membre;
import com.talkspace.app.core.modele.Message;

/** Comptes et discussions d'exemple pour la présentation du projet. */
public final class DonneesDemo {

    public static final String MOT_DE_PASSE = "123456";
    public static final String QUESTION = "Quel est le nom de votre école ?";
    private static final String REPONSE = "emsi";

    /** Prénom, nom, e-mail. */
    public static final String[][] COMPTES = {
            {"Nissrin", "Lachgar", "nissrin@emsi.ma"},
            {"Rihab", "Gouriani", "rihab@emsi.ma"},
            {"Chaima", "Abzikar", "chaima@emsi.ma"},
            {"Sokaina", "Amjad", "sokaina@emsi.ma"},
            {"Maroua", "Chakour", "maroua@emsi.ma"},
    };

    private DonneesDemo() {
    }

    /** Ajoute les comptes de démonstration absents ; ne modifie jamais un compte existant. */
    static void creerComptes(SQLiteDatabase db) {
        String hash = MotDePasse.hacher(MOT_DE_PASSE);
        String reponse = MotDePasse.hacher(REPONSE);
        for (String[] c : COMPTES) {
            ContentValues v = new ContentValues();
            v.put("prenom", c[0]);
            v.put("nom", c[1]);
            v.put("email", c[2]);
            v.put("mot_de_passe", hash);
            v.put("question_secrete", QUESTION);
            v.put("reponse_secrete", reponse);
            v.put("bio", "EMSI, promotion 2026-2027");
            v.put("est_demo", 1);
            db.insertWithOnConflict("utilisateur", null, v, SQLiteDatabase.CONFLICT_IGNORE);
        }
    }

    static void creerDiscussions(SQLiteDatabase db) {
        long t = System.currentTimeMillis() - 26 * 3600_000L;
        long nissrin = id(db, "nissrin@emsi.ma");
        long rihab = id(db, "rihab@emsi.ma");
        long chaima = id(db, "chaima@emsi.ma");
        long sokaina = id(db, "sokaina@emsi.ma");
        long maroua = id(db, "maroua@emsi.ma");

        long groupe = conversation(db, Conversation.GROUPE, "Projet TalkSpace", null, t);
        long[] equipe = {nissrin, rihab, chaima, sokaina, maroua};
        for (long u : equipe) {
            participant(db, groupe, u, u == nissrin ? Membre.ADMIN : Membre.MEMBRE, t);
        }
        message(db, groupe, nissrin, Message.SYSTEME, "Nissrin a créé le groupe", t);
        message(db, groupe, nissrin, Message.TEXTE, "Bienvenue ! On s'organise ici pour le projet.", t + 60_000);
        message(db, groupe, chaima, Message.TEXTE, "Parfait, je m'occupe de l'écran de discussion.", t + 180_000);
        long sondage = message(db, groupe, maroua, Message.SONDAGE, "Quand fait-on la répétition ?", t + 24 * 3600_000L);
        long[] options = new long[3];
        String[] libelles = {"Lundi matin", "Mardi après-midi", "Jeudi soir"};
        for (int i = 0; i < libelles.length; i++) {
            ContentValues v = new ContentValues();
            v.put("message_id", sondage);
            v.put("libelle", libelles[i]);
            options[i] = db.insertOrThrow("sondage_option", null, v);
        }
        voter(db, sondage, maroua, options[1]);
        voter(db, sondage, sokaina, options[1]);
        voter(db, sondage, chaima, options[0]);

        long prive = conversation(db, Conversation.PRIVE, "",
                Math.min(nissrin, rihab) + "-" + Math.max(nissrin, rihab), t);
        participant(db, prive, nissrin, Membre.MEMBRE, t);
        participant(db, prive, rihab, Membre.MEMBRE, t);
        message(db, prive, rihab, Message.TEXTE, "Salut Nissrin, la page de connexion est prête.", t + 25 * 3600_000L);
        message(db, prive, rihab, Message.TEXTE, "Tu peux la tester quand tu veux.", t + 25 * 3600_000L + 60_000);
    }

    private static long id(SQLiteDatabase db, String email) {
        try (Cursor c = db.rawQuery("SELECT id FROM utilisateur WHERE email = ?", new String[]{email})) {
            c.moveToFirst();
            return c.getLong(0);
        }
    }

    private static long conversation(SQLiteDatabase db, String type, String titre, String paire, long date) {
        ContentValues v = new ContentValues();
        v.put("type", type);
        v.put("titre", titre);
        v.put("paire_cle", paire);
        v.put("cree_le", date);
        return db.insertOrThrow("conversation", null, v);
    }

    private static void participant(SQLiteDatabase db, long conv, long user, String role, long date) {
        ContentValues v = new ContentValues();
        v.put("conversation_id", conv);
        v.put("utilisateur_id", user);
        v.put("role", role);
        v.put("ajoute_le", date);
        db.insertOrThrow("participant", null, v);
    }

    private static long message(SQLiteDatabase db, long conv, long user, String type, String texte, long date) {
        ContentValues v = new ContentValues();
        v.put("conversation_id", conv);
        v.put("expediteur_id", user);
        v.put("type", type);
        v.put("contenu", texte);
        v.put("horodatage", date);
        return db.insertOrThrow("message", null, v);
    }

    private static void voter(SQLiteDatabase db, long message, long user, long option) {
        ContentValues v = new ContentValues();
        v.put("message_id", message);
        v.put("utilisateur_id", user);
        v.put("option_id", option);
        db.insertOrThrow("sondage_vote", null, v);
    }
}
