package com.talkspace.app;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.talkspace.app.auth.MotDePasse;

import org.junit.Test;

public class MotDePasseTest {

    @Test
    public void bonMotDePasseAccepteEtMauvaisRefuse() {
        String hash = MotDePasse.hacher("emsi2026");
        assertTrue(MotDePasse.verifier("emsi2026", hash));
        assertFalse(MotDePasse.verifier("emsi2027", hash));
        assertFalse(MotDePasse.verifier(null, hash));
    }

    @Test
    public void leSelRendChaqueHachageUnique() {
        assertNotEquals(MotDePasse.hacher("emsi2026"), MotDePasse.hacher("emsi2026"));
    }

    @Test
    public void ancienHachageSha256ToujoursVerifiable() {
        // SHA-256 de "123456", tel que l'enregistrait la version 1.0.
        String v1 = "8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92";
        assertTrue(MotDePasse.estAncienFormat(v1));
        assertTrue(MotDePasse.verifier("123456", v1));
        assertFalse(MotDePasse.verifier("1234567", v1));
    }

    @Test
    public void aucunMotDePasseNeCorrespondAuxContactsImportes() {
        assertFalse(MotDePasse.verifier("!", "!"));
        assertFalse(MotDePasse.verifier("", ""));
    }
}
