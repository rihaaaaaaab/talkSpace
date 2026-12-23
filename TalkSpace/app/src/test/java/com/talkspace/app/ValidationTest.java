package com.talkspace.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.talkspace.app.auth.Validation;

import org.junit.Test;

public class ValidationTest {

    @Test
    public void email() {
        assertTrue(Validation.email("nissrin@emsi.ma"));
        assertTrue(Validation.email(" rihab.gouriani@emsi-edu.ma "));
        assertFalse(Validation.email("invalide"));
        assertFalse(Validation.email("a@b"));
        assertFalse(Validation.email(null));
    }

    @Test
    public void nom() {
        assertTrue(Validation.nom("Nissrin"));
        assertFalse(Validation.nom(" A "));
        assertFalse(Validation.nom(null));
    }

    @Test
    public void nouveauMotDePasse() {
        assertTrue(Validation.nouveauMotDePasse("projet2026"));
        assertFalse(Validation.nouveauMotDePasse("emsi26"));
        assertFalse(Validation.nouveauMotDePasse("sanschiffre"));
        assertFalse(Validation.nouveauMotDePasse("12345678"));
        assertFalse(Validation.nouveauMotDePasse(null));
    }

    @Test
    public void force() {
        assertEquals(0, Validation.force(""));
        assertEquals(1, Validation.force("abc"));
        assertEquals(2, Validation.force("projet26"));
        assertEquals(4, Validation.force("Projet-2026"));
    }
}
