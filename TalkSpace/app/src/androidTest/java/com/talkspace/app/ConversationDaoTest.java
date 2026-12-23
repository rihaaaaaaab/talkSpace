package com.talkspace.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.talkspace.app.accueil.ConversationDao;
import com.talkspace.app.accueil.ConversationDao.Filtre;
import com.talkspace.app.chat.MessageDao;
import com.talkspace.app.core.modele.Conversation;
import com.talkspace.app.core.modele.Message;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

@RunWith(AndroidJUnit4.class)
public class ConversationDaoTest extends BaseDeTest {

    private long texte(long conv, long de, String t) {
        return new MessageDao(base).envoyer(conv, de, Message.TEXTE, t, "", -1);
    }

    @Test
    public void uneSeuleDiscussionPriveeParPaire() {
        ConversationDao dao = new ConversationDao(base);
        assertEquals(dao.ouvrirPrivee(ana, lina), dao.ouvrirPrivee(lina, ana));
    }

    @Test
    public void listeTrieeEtNonLus() throws Exception {
        ConversationDao dao = new ConversationDao(base);
        long avecLina = dao.ouvrirPrivee(ana, lina);
        long avecSara = dao.ouvrirPrivee(ana, sara);
        assertTrue("sans message, rien à afficher", dao.lister(ana, Filtre.TOUTES, "").isEmpty());

        texte(avecSara, sara, "Bonjour");
        Thread.sleep(5);
        texte(avecLina, ana, "Salut");
        List<Conversation> liste = dao.lister(ana, Filtre.TOUTES, "");
        assertEquals(avecLina, liste.get(0).id);
        assertEquals("Vous : Salut", liste.get(0).apercu);
        assertEquals("Sara Trois", liste.get(1).titre);
        assertEquals(1, liste.get(1).nonLus);
        assertEquals(1, dao.nombreNonLues(ana));

        dao.epingler(avecSara, ana, true);
        assertEquals(avecSara, dao.lister(ana, Filtre.TOUTES, "").get(0).id);
        assertEquals(1, dao.lister(ana, Filtre.TOUTES, "SALUT").size());
    }

    @Test
    public void archiveQuiRessortSaufEnSourdine() {
        ConversationDao dao = new ConversationDao(base);
        long conv = dao.ouvrirPrivee(ana, lina);
        texte(conv, lina, "1");
        dao.archiver(conv, ana, true);
        assertTrue(dao.lister(ana, Filtre.TOUTES, "").isEmpty());
        assertEquals(1, dao.lister(ana, Filtre.ARCHIVEES, "").size());
        texte(conv, lina, "2");
        assertEquals(1, dao.lister(ana, Filtre.TOUTES, "").size());
        dao.archiver(conv, ana, true);
        dao.rendreMuette(conv, ana, true);
        texte(conv, lina, "3");
        assertTrue(dao.lister(ana, Filtre.TOUTES, "").isEmpty());
    }

    @Test
    public void supprimerNEffaceQuePourMoi() {
        ConversationDao dao = new ConversationDao(base);
        long conv = dao.ouvrirPrivee(ana, lina);
        texte(conv, lina, "Garde-le");
        dao.supprimerPourMoi(conv, ana);
        assertTrue(dao.lister(ana, Filtre.TOUTES, "").isEmpty());
        assertEquals(1, new MessageDao(base).charger(conv, lina).size());
        texte(conv, lina, "Nouveau");
        assertEquals(1, new MessageDao(base).charger(conv, ana).size());
    }

    @Test
    public void inaccessibleAuxNonParticipantes() {
        ConversationDao dao = new ConversationDao(base);
        long conv = dao.ouvrirPrivee(ana, lina);
        assertNull(dao.parId(conv, sara));
        assertFalse(dao.parId(conv, ana).estGroupe());
        assertEquals(lina, dao.parId(conv, ana).autreId);
    }
}
