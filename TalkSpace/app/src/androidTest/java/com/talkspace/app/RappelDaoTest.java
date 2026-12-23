package com.talkspace.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.talkspace.app.accueil.ConversationDao;
import com.talkspace.app.core.modele.Rappel;
import com.talkspace.app.rappels.RappelDao;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

@RunWith(AndroidJUnit4.class)
public class RappelDaoTest extends BaseDeTest {

    @Test
    public void ordreEtReprogrammation() {
        RappelDao dao = new RappelDao(base);
        long conv = new ConversationDao(base).ouvrirPrivee(ana, lina);
        Rappel tard = dao.ajouter(ana, "Rendre le rapport", 3000, conv);
        Rappel tot = dao.ajouter(ana, "Réunion", 1000, -1);
        dao.ajouter(lina, "Privé", 5000, -1);
        assertEquals(conv, tard.conversationId);
        assertEquals(-1, tot.conversationId);

        List<Rappel> liste = dao.lister(ana);
        assertEquals(2, liste.size());
        assertEquals(tot.id, liste.get(0).id);
        assertEquals(2, dao.aVenir(2000).size());

        dao.terminer(tot.id, true);
        assertEquals(tard.id, dao.lister(ana).get(0).id);
        dao.terminer(tard.id, true);
        assertEquals(1, dao.aVenir(2000).size());
        dao.supprimer(tard.id);
        assertTrue(dao.parId(tard.id) == null);
    }
}
