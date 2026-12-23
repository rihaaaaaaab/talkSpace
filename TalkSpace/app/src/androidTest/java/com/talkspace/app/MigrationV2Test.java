package com.talkspace.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.talkspace.app.accueil.ConversationDao;
import com.talkspace.app.auth.CompteDao;
import com.talkspace.app.chat.MessageDao;
import com.talkspace.app.core.db.DonneesDemo;
import com.talkspace.app.core.db.TalkSpaceDatabase;
import com.talkspace.app.core.modele.Membre;
import com.talkspace.app.core.modele.Message;
import com.talkspace.app.core.util.Dates;
import com.talkspace.app.groupes.GroupeDao;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

/** Une base créée par la version 1.0 doit être conservée lors de la mise à jour. */
@RunWith(AndroidJUnit4.class)
public class MigrationV2Test {

    private static final String NOM = "migration-test.db";
    private static final String SHA_123456 =
            "8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92";

    @Test
    public void comptesEtMessagesConserves() {
        Context context = BaseDeTest.contexte();
        context.deleteDatabase(NOM);
        SQLiteDatabase v2 = context.openOrCreateDatabase(NOM, Context.MODE_PRIVATE, null);
        v2.execSQL("CREATE TABLE utilisateur (id INTEGER PRIMARY KEY AUTOINCREMENT, nom TEXT NOT NULL, prenom TEXT NOT NULL, email TEXT NOT NULL UNIQUE, mot_de_passe TEXT NOT NULL, bio TEXT, statut TEXT, presence TEXT, en_ligne_visible INTEGER DEFAULT 1, date_naissance TEXT, photo_uri TEXT)");
        v2.execSQL("CREATE TABLE conversation (id INTEGER PRIMARY KEY AUTOINCREMENT, titre TEXT NOT NULL, type TEXT NOT NULL, contact_id INTEGER DEFAULT -1, admin_id INTEGER DEFAULT -1, dernier_message TEXT, dernier_horodatage TEXT, non_lus INTEGER DEFAULT 0)");
        v2.execSQL("CREATE TABLE message (id INTEGER PRIMARY KEY AUTOINCREMENT, conversation_id INTEGER NOT NULL, expediteur_id INTEGER NOT NULL, expediteur_nom TEXT NOT NULL, type TEXT NOT NULL, contenu TEXT NOT NULL, media_uri TEXT, horodatage TEXT NOT NULL, statut TEXT NOT NULL, est_moi INTEGER DEFAULT 1, FOREIGN KEY(conversation_id) REFERENCES conversation(id) ON DELETE CASCADE)");
        v2.execSQL("CREATE TABLE groupe_membre (id INTEGER PRIMARY KEY AUTOINCREMENT, conversation_id INTEGER NOT NULL, utilisateur_id INTEGER NOT NULL, role TEXT NOT NULL, date_ajout TEXT NOT NULL)");
        v2.execSQL("INSERT INTO utilisateur (id, nom, prenom, email, mot_de_passe, bio) VALUES (1,'Lachgar','Nissrin','nissrin@emsi.ma','" + SHA_123456 + "','Ma bio'), (2,'Test','Yasmine','yasmine@emsi.ma','" + SHA_123456 + "',NULL)");
        v2.execSQL("INSERT INTO conversation (id, titre, type, contact_id, admin_id) VALUES (1,'Yasmine Test','PRIVE',2,1), (2,'Équipe','GROUPE',-1,1)");
        v2.execSQL("INSERT INTO groupe_membre (conversation_id, utilisateur_id, role, date_ajout) VALUES (2,2,'MEMBRE','10:00')");
        v2.execSQL("INSERT INTO message (conversation_id, expediteur_id, expediteur_nom, type, contenu, horodatage, statut) VALUES (1,1,'Nissrin','TEXTE','Salut','14:05','LU'), (1,2,'Yasmine','TEXTE','Bien reçu','14:06','LU'), (1,2,'Yasmine','FICHIER','📎 cours.pdf','14:07','REMIS'), (2,2,'Yasmine','TEXTE','Bonjour','09:00','ENVOYE')");
        v2.setVersion(2);
        v2.close();

        TalkSpaceDatabase base = new TalkSpaceDatabase(context, NOM);
        MessageDao messages = new MessageDao(base);
        List<Message> liste = messages.charger(1, 1);
        assertEquals(3, liste.size());
        assertEquals("cours.pdf", liste.get(2).contenu);
        assertEquals("14:05", Dates.heure(liste.get(0).horodatage));
        assertTrue(liste.get(0).lu);
        assertFalse(liste.get(2).lu);
        assertEquals(1, new ConversationDao(base).parId(1, 1).nonLus);

        CompteDao comptes = new CompteDao(base);
        assertEquals("Ma bio", comptes.authentifier("nissrin@emsi.ma", "123456").bio);
        assertNotNull("après remplacement du hachage", comptes.authentifier("nissrin@emsi.ma", "123456"));
        assertEquals(2, comptes.authentifier("yasmine@emsi.ma", "123456").id);
        for (String[] c : DonneesDemo.COMPTES) {
            assertNotNull(c[2], comptes.authentifier(c[2], DonneesDemo.MOT_DE_PASSE));
        }

        List<Membre> membres = new GroupeDao(base).membres(2);
        assertEquals(1, membres.size());
        assertTrue("un groupe sans admin en retrouve une", membres.get(0).estAdmin());
        assertEquals(1, new ConversationDao(base).ouvrirPrivee(2, 1));
        base.close();
        context.deleteDatabase(NOM);
    }
}
