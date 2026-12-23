package com.talkspace.app.core.db;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * Base SQLite unique de l'application (SQLiteOpenHelper, chapitre 3 du cours).
 * Une seule instance est partagée : ne jamais appeler close() depuis un écran.
 */
public class TalkSpaceDatabase extends SQLiteOpenHelper {

    private static final String NOM = "emsichat.db";
    static final int VERSION = 3;

    private static TalkSpaceDatabase instance;

    public static synchronized TalkSpaceDatabase get(Context context) {
        if (instance == null) {
            instance = new TalkSpaceDatabase(context.getApplicationContext(), NOM);
        }
        return instance;
    }

    /** Constructeur public pour les tests : un nom null crée une base en mémoire. */
    public TalkSpaceDatabase(Context context, String nom) {
        super(context, nom, null, VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        creerTables(db);
        DonneesDemo.creerComptes(db);
        DonneesDemo.creerDiscussions(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int ancienne, int nouvelle) {
        if (ancienne == 2) {
            MigrationV2.executer(db);
        } else {
            for (String t : new String[]{"groupe_membre", "message", "conversation", "utilisateur"}) {
                db.execSQL("DROP TABLE IF EXISTS " + t);
            }
            onCreate(db);
        }
    }

    static void creerTables(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE utilisateur ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "nom TEXT NOT NULL, "
                + "prenom TEXT NOT NULL, "
                + "email TEXT NOT NULL UNIQUE, "
                + "mot_de_passe TEXT NOT NULL, "
                + "question_secrete TEXT NOT NULL DEFAULT '', "
                + "reponse_secrete TEXT NOT NULL DEFAULT '', "
                + "bio TEXT NOT NULL DEFAULT '', "
                + "statut TEXT NOT NULL DEFAULT 'Disponible', "
                + "date_naissance TEXT NOT NULL DEFAULT '', "
                + "photo_uri TEXT NOT NULL DEFAULT '', "
                + "activite_visible INTEGER NOT NULL DEFAULT 1, "
                + "derniere_activite INTEGER NOT NULL DEFAULT 0, "
                + "est_demo INTEGER NOT NULL DEFAULT 0)");

        // paire_cle = "petitId-grandId" : garantit une seule discussion privée par paire.
        db.execSQL("CREATE TABLE conversation ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "type TEXT NOT NULL, "
                + "titre TEXT NOT NULL DEFAULT '', "
                + "description TEXT NOT NULL DEFAULT '', "
                + "photo_uri TEXT NOT NULL DEFAULT '', "
                + "paire_cle TEXT UNIQUE, "
                + "cree_le INTEGER NOT NULL)");

        // Tout ce qui est propre à une personne dans une discussion.
        db.execSQL("CREATE TABLE participant ("
                + "conversation_id INTEGER NOT NULL REFERENCES conversation(id) ON DELETE CASCADE, "
                + "utilisateur_id INTEGER NOT NULL REFERENCES utilisateur(id) ON DELETE CASCADE, "
                + "role TEXT NOT NULL DEFAULT 'MEMBRE', "
                + "ajoute_le INTEGER NOT NULL, "
                + "dernier_lu_id INTEGER NOT NULL DEFAULT 0, "
                + "masque_avant_id INTEGER NOT NULL DEFAULT 0, "
                + "epingle INTEGER NOT NULL DEFAULT 0, "
                + "archive INTEGER NOT NULL DEFAULT 0, "
                + "muet INTEGER NOT NULL DEFAULT 0, "
                + "brouillon TEXT NOT NULL DEFAULT '', "
                + "PRIMARY KEY (conversation_id, utilisateur_id))");

        db.execSQL("CREATE TABLE message ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "conversation_id INTEGER NOT NULL REFERENCES conversation(id) ON DELETE CASCADE, "
                + "expediteur_id INTEGER NOT NULL REFERENCES utilisateur(id) ON DELETE CASCADE, "
                + "type TEXT NOT NULL, "
                + "contenu TEXT NOT NULL DEFAULT '', "
                + "media_uri TEXT NOT NULL DEFAULT '', "
                + "horodatage INTEGER NOT NULL, "
                + "modifie INTEGER NOT NULL DEFAULT 0, "
                + "supprime INTEGER NOT NULL DEFAULT 0, "
                + "reponse_a_id INTEGER)");

        db.execSQL("CREATE TABLE reaction ("
                + "message_id INTEGER NOT NULL REFERENCES message(id) ON DELETE CASCADE, "
                + "utilisateur_id INTEGER NOT NULL REFERENCES utilisateur(id) ON DELETE CASCADE, "
                + "emoji TEXT NOT NULL, "
                + "PRIMARY KEY (message_id, utilisateur_id))");

        db.execSQL("CREATE TABLE favori ("
                + "message_id INTEGER NOT NULL REFERENCES message(id) ON DELETE CASCADE, "
                + "utilisateur_id INTEGER NOT NULL REFERENCES utilisateur(id) ON DELETE CASCADE, "
                + "PRIMARY KEY (message_id, utilisateur_id))");

        db.execSQL("CREATE TABLE sondage_option ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "message_id INTEGER NOT NULL REFERENCES message(id) ON DELETE CASCADE, "
                + "libelle TEXT NOT NULL)");

        // Clé (message, utilisateur) : une seule voix par personne et par sondage.
        db.execSQL("CREATE TABLE sondage_vote ("
                + "message_id INTEGER NOT NULL REFERENCES message(id) ON DELETE CASCADE, "
                + "utilisateur_id INTEGER NOT NULL REFERENCES utilisateur(id) ON DELETE CASCADE, "
                + "option_id INTEGER NOT NULL REFERENCES sondage_option(id) ON DELETE CASCADE, "
                + "PRIMARY KEY (message_id, utilisateur_id))");

        db.execSQL("CREATE TABLE rappel ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "utilisateur_id INTEGER NOT NULL REFERENCES utilisateur(id) ON DELETE CASCADE, "
                + "titre TEXT NOT NULL, "
                + "echeance INTEGER NOT NULL, "
                + "conversation_id INTEGER REFERENCES conversation(id) ON DELETE SET NULL, "
                + "termine INTEGER NOT NULL DEFAULT 0)");

        db.execSQL("CREATE INDEX idx_message_conversation ON message(conversation_id, id)");
        db.execSQL("CREATE INDEX idx_participant_utilisateur ON participant(utilisateur_id)");
        db.execSQL("CREATE INDEX idx_option_message ON sondage_option(message_id)");
        db.execSQL("CREATE INDEX idx_rappel_utilisateur ON rappel(utilisateur_id, echeance)");
    }
}
