package com.talkspace.app.core.db;

import android.database.sqlite.SQLiteDatabase;

import com.talkspace.app.core.util.Dates;

/**
 * Passage de la base de la version 1.0 (version 2) à la version 3 sans perdre les comptes ni les messages.
 *
 * L'ancienne base ne gardait que l'heure ("14:05") : la date réelle est inconnue.
 * Les anciens messages sont donc datés de la veille de la mise à jour, dans leur ordre d'origine.
 */
final class MigrationV2 {

    private MigrationV2() {
    }

    static void executer(SQLiteDatabase db) {
        db.execSQL("ALTER TABLE groupe_membre RENAME TO v2_membre");
        db.execSQL("ALTER TABLE message RENAME TO v2_message");
        db.execSQL("ALTER TABLE conversation RENAME TO v2_conversation");
        db.execSQL("ALTER TABLE utilisateur RENAME TO v2_utilisateur");
        TalkSpaceDatabase.creerTables(db);

        long hier = Dates.debutDuJour(System.currentTimeMillis()) - Dates.JOUR_MS;

        db.execSQL("INSERT INTO utilisateur (id, nom, prenom, email, mot_de_passe, bio, statut, "
                + "date_naissance, photo_uri, activite_visible) "
                + "SELECT id, nom, prenom, LOWER(email), mot_de_passe, COALESCE(bio, ''), "
                + "COALESCE(statut, 'Disponible'), COALESCE(date_naissance, ''), "
                + "COALESCE(photo_uri, ''), COALESCE(en_ligne_visible, 1) FROM v2_utilisateur");

        db.execSQL("INSERT OR IGNORE INTO conversation (id, type, titre, paire_cle, cree_le) "
                + "SELECT id, type, titre, "
                + "CASE WHEN type = 'PRIVE' THEN MIN(admin_id, contact_id) || '-' || MAX(admin_id, contact_id) END, "
                + hier + " FROM v2_conversation "
                + "WHERE type = 'GROUPE' OR (admin_id <> contact_id "
                + "AND admin_id IN (SELECT id FROM utilisateur) "
                + "AND contact_id IN (SELECT id FROM utilisateur)) ORDER BY id");

        for (String colonne : new String[]{"admin_id", "contact_id"}) {
            db.execSQL("INSERT INTO participant (conversation_id, utilisateur_id, ajoute_le) "
                    + "SELECT v.id, v." + colonne + ", " + hier + " FROM v2_conversation v "
                    + "JOIN conversation c ON c.id = v.id WHERE v.type = 'PRIVE'");
        }
        db.execSQL("INSERT OR IGNORE INTO participant (conversation_id, utilisateur_id, role, ajoute_le) "
                + "SELECT m.conversation_id, m.utilisateur_id, m.role, " + hier + " FROM v2_membre m "
                + "JOIN conversation c ON c.id = m.conversation_id AND c.type = 'GROUPE' "
                + "JOIN utilisateur u ON u.id = m.utilisateur_id");

        // "14:05" devient une heure de la veille ; l'ordre des messages reste celui des identifiants.
        db.execSQL("INSERT INTO message (id, conversation_id, expediteur_id, type, contenu, media_uri, horodatage) "
                + "SELECT m.id, m.conversation_id, m.expediteur_id, m.type, "
                + "CASE WHEN m.type = 'FICHIER' THEN TRIM(REPLACE(m.contenu, '📎', '')) ELSE m.contenu END, "
                + "COALESCE(m.media_uri, ''), " + hier
                + " + CAST(SUBSTR(m.horodatage, 1, 2) AS INTEGER) * 3600000"
                + " + CAST(SUBSTR(m.horodatage, 4, 2) AS INTEGER) * 60000 "
                + "FROM v2_message m JOIN conversation c ON c.id = m.conversation_id "
                + "JOIN utilisateur u ON u.id = m.expediteur_id");

        // Un message non lu en version 2 reste non lu : on s'arrête juste avant le premier.
        db.execSQL("UPDATE participant SET dernier_lu_id = COALESCE("
                + "(SELECT MIN(m.id) - 1 FROM v2_message m WHERE m.conversation_id = participant.conversation_id "
                + "AND m.expediteur_id <> participant.utilisateur_id AND m.statut <> 'LU'), "
                + "(SELECT MAX(m.id) FROM v2_message m WHERE m.conversation_id = participant.conversation_id), 0)");

        // Un groupe dont l'administratrice était partie en retrouve une.
        db.execSQL("UPDATE participant SET role = 'ADMIN' WHERE rowid IN ("
                + "SELECT MIN(p.rowid) FROM participant p JOIN conversation c ON c.id = p.conversation_id "
                + "WHERE c.type = 'GROUPE' AND NOT EXISTS (SELECT 1 FROM participant a "
                + "WHERE a.conversation_id = p.conversation_id AND a.role = 'ADMIN') "
                + "GROUP BY p.conversation_id)");

        db.execSQL("DROP TABLE v2_membre");
        db.execSQL("DROP TABLE v2_message");
        db.execSQL("DROP TABLE v2_conversation");
        db.execSQL("DROP TABLE v2_utilisateur");

        DonneesDemo.creerComptes(db);
    }
}
