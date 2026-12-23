package com.talkspace.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.talkspace.app.core.modele.Message;
import com.talkspace.app.core.util.Dates;
import com.talkspace.app.core.util.Textes;

import org.junit.Test;

import java.time.LocalDateTime;
import java.time.ZoneId;

public class TextesEtDatesTest {

    private static long ms(int mois, int jour, int heure, int minute) {
        return LocalDateTime.of(2026, mois, jour, heure, minute)
                .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    private final long maintenant = ms(12, 22, 15, 30);

    @Test
    public void initiales() {
        assertEquals("RG", Textes.initiales("Rihab Gouriani"));
        assertEquals("EP", Textes.initiales("Équipe Projet EMSI"));
        assertEquals("NI", Textes.initiales("Nissrin"));
        assertEquals("?", Textes.initiales("  "));
    }

    @Test
    public void rechercheSansAccentsNiMajuscules() {
        assertTrue(Textes.contient("Équipe Projet", "equipe"));
        assertTrue(Textes.contient("Équipe Projet", ""));
        assertFalse(Textes.contient("Équipe Projet", "cours"));
    }

    @Test
    public void jourLisible() {
        assertEquals("Aujourd'hui", Dates.jour(ms(12, 22, 0, 1), maintenant));
        assertEquals("Hier", Dates.jour(ms(12, 21, 23, 59), maintenant));
        assertEquals("Demain", Dates.jour(ms(12, 23, 8, 0), maintenant));
        assertEquals("Vendredi", Dates.jour(ms(12, 18, 8, 0), maintenant));
        assertEquals("3 mars 2026", Dates.jour(ms(3, 3, 8, 0), maintenant));
    }

    @Test
    public void dateDansLaListe() {
        assertEquals("09:05", Dates.liste(ms(12, 22, 9, 5), maintenant));
        assertEquals("Hier", Dates.liste(ms(12, 21, 9, 5), maintenant));
        assertEquals("03/03/26", Dates.liste(ms(3, 3, 9, 5), maintenant));
        assertEquals("", Dates.liste(0, maintenant));
    }

    @Test
    public void apercuDesMessages() {
        assertEquals("Photo", Message.apercu(Message.IMAGE, "", false));
        assertEquals("Fichier : cours.pdf", Message.apercu(Message.FICHIER, "cours.pdf", false));
        assertEquals("Message supprimé", Message.apercu(Message.TEXTE, "secret", true));
    }
}
