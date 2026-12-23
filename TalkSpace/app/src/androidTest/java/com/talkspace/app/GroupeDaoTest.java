package com.talkspace.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.talkspace.app.accueil.ConversationDao;
import com.talkspace.app.chat.MessageDao;
import com.talkspace.app.core.modele.Membre;
import com.talkspace.app.core.modele.Message;
import com.talkspace.app.groupes.GroupeDao;
import com.talkspace.app.groupes.SondageDao;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@RunWith(AndroidJUnit4.class)
public class GroupeDaoTest extends BaseDeTest {

    private GroupeDao dao;
    private long groupe;

    @Before
    public void preparer() {
        dao = new GroupeDao(base);
        groupe = dao.creer("Révisions", "", ana, Collections.singletonList(lina));
    }

    @Test
    public void seuleUneAdminGereLeGroupe() {
        assertFalse(dao.modifier(groupe, lina, "Pirate", ""));
        assertFalse(dao.retirer(groupe, lina, ana));
        assertFalse(dao.ajouter(groupe, lina, Collections.singletonList(sara)));
        assertTrue(dao.ajouter(groupe, ana, Collections.singletonList(sara)));
        assertEquals(3, dao.membres(groupe).size());
        assertTrue(dao.retirer(groupe, ana, sara));
        assertNull(new ConversationDao(base).parId(groupe, sara));
        assertTrue(dao.modifier(groupe, ana, "Examens", "Salle 12"));
        assertEquals("Examens", new ConversationDao(base).parId(groupe, lina).titre);
    }

    @Test
    public void ilResteToujoursUneAdmin() {
        dao.quitter(groupe, ana);
        List<Membre> membres = dao.membres(groupe);
        assertEquals(1, membres.size());
        assertTrue(membres.get(0).estAdmin());
        dao.quitter(groupe, lina);
        assertNull(new ConversationDao(base).parId(groupe, lina));
    }

    @Test
    public void uneAdminPeutModererEtNommer() {
        long id = new MessageDao(base).envoyer(groupe, lina, Message.TEXTE, "Hors sujet", "", -1);
        assertNotNull(new MessageDao(base).supprimer(id, ana));
        assertTrue(dao.definirRole(groupe, ana, lina, Membre.ADMIN));
        assertTrue(dao.definirRole(groupe, lina, ana, Membre.MEMBRE));
        assertFalse(dao.definirRole(groupe, ana, lina, Membre.MEMBRE));
    }

    @Test
    public void unVoteParPersonne() {
        SondageDao sondages = new SondageDao(base);
        long id = sondages.creer(groupe, ana, "Quand ?", Arrays.asList("Lundi", "Mardi"));
        Message m = sondage(ana, id);
        long lundi = m.options.get(0).id;
        long mardi = m.options.get(1).id;
        assertTrue(sondages.voter(id, lina, lundi));
        assertTrue(sondages.voter(id, lina, mardi));
        assertFalse("non membre", sondages.voter(id, sara, lundi));
        m = sondage(lina, id);
        assertEquals(0, m.options.get(0).votes);
        assertEquals(1, m.options.get(1).votes);
        assertTrue(m.options.get(1).monVote);
        assertFalse(sondage(ana, id).options.get(1).monVote);
        sondages.voter(id, lina, mardi);
        assertEquals(0, sondage(lina, id).options.get(1).votes);
    }

    private Message sondage(long pour, long id) {
        for (Message m : new MessageDao(base).charger(groupe, pour)) if (m.id == id) return m;
        throw new AssertionError("Sondage introuvable");
    }
}
