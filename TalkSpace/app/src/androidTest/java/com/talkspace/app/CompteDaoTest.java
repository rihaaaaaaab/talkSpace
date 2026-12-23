package com.talkspace.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.talkspace.app.auth.CompteDao;
import com.talkspace.app.core.db.DonneesDemo;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class CompteDaoTest extends BaseDeTest {

    @Test
    public void connexionSansTenirCompteDesMajusculesDeLEmail() {
        CompteDao dao = new CompteDao(base);
        assertEquals(ana, dao.authentifier(" ANA@test.ma ", "motdepasse1").id);
        assertNull(dao.authentifier("ana@test.ma", "autre"));
        assertNull(dao.authentifier("inconnue@test.ma", "motdepasse1"));
    }

    @Test
    public void tousLesComptesDeDemonstrationFonctionnent() {
        CompteDao dao = new CompteDao(base);
        for (String[] c : DonneesDemo.COMPTES) {
            assertNotNull(c[2], dao.authentifier(c[2], DonneesDemo.MOT_DE_PASSE));
        }
    }

    @Test
    public void emailDejaUtiliseRefuse() {
        assertEquals(-1, new CompteDao(base).inscrire("X", "Y", "Ana@Test.ma", "motdepasse1", "q", "r"));
    }

    @Test
    public void reinitialisationReserveeALaBonneReponse() {
        CompteDao dao = new CompteDao(base);
        assertFalse(dao.reinitialiser("lina@test.ma", "Casablanca", "nouveau123"));
        assertNotNull(dao.authentifier("lina@test.ma", "motdepasse1"));
        assertTrue(dao.reinitialiser("lina@test.ma", " fes ", "nouveau123"));
        assertNotNull(dao.authentifier("lina@test.ma", "nouveau123"));
        assertNull(dao.authentifier("lina@test.ma", "motdepasse1"));
    }

    @Test
    public void changementDeMotDePasseExigeLAncien() {
        CompteDao dao = new CompteDao(base);
        assertFalse(dao.changerMotDePasse(ana, "faux", "nouveau123"));
        assertTrue(dao.changerMotDePasse(ana, "motdepasse1", "nouveau123"));
        assertFalse(dao.definirQuestion(ana, "motdepasse1", "Animal ?", "Chat"));
        assertTrue(dao.definirQuestion(ana, "nouveau123", "Animal ?", "Chat"));
        assertEquals("Animal ?", dao.question("ana@test.ma"));
    }
}
