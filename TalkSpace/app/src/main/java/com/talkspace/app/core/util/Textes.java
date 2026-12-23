package com.talkspace.app.core.util;

import java.text.Normalizer;
import java.util.Locale;

public final class Textes {

    private Textes() {
    }

    /** Minuscules sans accents, pour comparer « Équipe » et « equipe ». */
    public static String normaliser(String texte) {
        if (texte == null) return "";
        return Normalizer.normalize(texte.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    public static boolean contient(String texte, String recherche) {
        return normaliser(texte).contains(normaliser(recherche));
    }

    public static String initiales(String nom) {
        String propre = normaliser(nom).toUpperCase(Locale.ROOT);
        if (propre.isEmpty()) return "?";
        String[] mots = propre.split("\\s+");
        if (mots.length == 1) return mots[0].substring(0, Math.min(2, mots[0].length()));
        return mots[0].substring(0, 1) + mots[1].substring(0, 1);
    }
}
