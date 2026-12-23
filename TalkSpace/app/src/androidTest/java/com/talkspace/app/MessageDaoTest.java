package com.talkspace.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.talkspace.app.accueil.ConversationDao;
import com.talkspace.app.chat.MessageDao;
import com.talkspace.app.core.modele.Message;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class MessageDaoTest extends BaseDeTest {

    private MessageDao dao;
    private long conv;

    @Before
    public void preparer() {
        dao = new MessageDao(base);
        conv = new ConversationDao(base).ouvrirPrivee(ana, lina);
    }

    private Message premier(long pour) {
        return dao.charger(conv, pour).get(0);
    }

    @Test
    public void accuseDeLectureReel() {
        dao.envoyer(conv, ana, Message.TEXTE, "Coucou", "", -1);
        assertFalse(premier(ana).lu);
        dao.marquerLue(conv, lina);
        assertTrue(premier(ana).lu);
    }

    @Test
    public void reponseCitee() {
        long id = dao.envoyer(conv, ana, Message.TEXTE, "On se voit ?", "", -1);
        dao.envoyer(conv, lina, Message.TEXTE, "Oui", "", id);
        Message m = dao.charger(conv, ana).get(1);
        assertEquals("On se voit ?", m.reponseExtrait);
        assertEquals("Ana", m.reponseAuteur);
        dao.supprimer(id, ana);
        assertEquals("Message supprimé", dao.charger(conv, ana).get(1).reponseExtrait);
    }

    @Test
    public void seuleLAuteurePeutModifierOuSupprimer() {
        long id = dao.envoyer(conv, ana, Message.TEXTE, "Bonjuor", "", -1);
        assertFalse(dao.modifier(id, lina, "pirate"));
        assertNull(dao.supprimer(id, lina));
        assertTrue(dao.modifier(id, ana, "Bonjour"));
        assertTrue(premier(lina).modifie);
        assertEquals("", dao.supprimer(id, ana));
        assertTrue(premier(lina).supprime);
        assertFalse(dao.modifier(id, ana, "encore"));
    }

    @Test
    public void reactionsEtFavoris() {
        long id = dao.envoyer(conv, ana, Message.TEXTE, "Fini !", "", -1);
        dao.reagir(id, ana, "👍");
        dao.reagir(id, lina, "👍");
        assertEquals(Integer.valueOf(2), premier(ana).reactions.get("👍"));
        dao.reagir(id, lina, "🎉");
        assertEquals("🎉", premier(lina).maReaction);
        assertEquals("👍", premier(ana).maReaction);
        dao.reagir(id, lina, "🎉");
        assertNull(premier(lina).maReaction);

        dao.basculerFavori(id, lina);
        assertTrue(premier(lina).favori);
        assertFalse(premier(ana).favori);
        assertEquals(1, dao.favoris(lina).size());
        dao.basculerFavori(id, lina);
        assertTrue(dao.favoris(lina).isEmpty());
    }

    @Test
    public void unFichierTransfereNEstPasEfface() {
        long autre = new ConversationDao(base).ouvrirPrivee(ana, sara);
        long id = dao.envoyer(conv, ana, Message.IMAGE, "", "file:///x.jpg", -1);
        long copie = dao.envoyer(autre, ana, Message.IMAGE, "", "file:///x.jpg", -1);
        assertEquals("", dao.supprimer(id, ana));
        assertEquals("file:///x.jpg", dao.supprimer(copie, ana));
    }

    @Test
    public void uneInconnueNePeutPasEcrire() {
        assertEquals(-1, dao.envoyer(conv, sara, Message.TEXTE, "Intruse", "", -1));
    }
}
