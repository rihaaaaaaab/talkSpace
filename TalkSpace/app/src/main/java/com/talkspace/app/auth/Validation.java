package com.talkspace.app.auth;

import java.util.regex.Pattern;

/** Règles de saisie, indépendantes d'Android pour être testables facilement. */
public final class Validation {

    public static final int LONGUEUR_MIN = 8;
    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private Validation() {
    }

    public static boolean email(String email) {
        return email != null && EMAIL.matcher(email.trim()).matches();
    }

    public static boolean nom(String nom) {
        return nom != null && nom.trim().length() >= 2;
    }

    /** Pour un nouveau mot de passe : 8 caractères, avec au moins une lettre et un chiffre. */
    public static boolean nouveauMotDePasse(String mdp) {
        return mdp != null && mdp.length() >= LONGUEUR_MIN && force(mdp) >= 2;
    }

    /** 0 = vide ou très faible, 4 = très bon. */
    public static int force(String mdp) {
        if (mdp == null || mdp.isEmpty()) return 0;
        boolean lettre = mdp.chars().anyMatch(Character::isLetter);
        boolean chiffre = mdp.chars().anyMatch(Character::isDigit);
        boolean casse = mdp.chars().anyMatch(Character::isUpperCase)
                && mdp.chars().anyMatch(Character::isLowerCase);
        boolean symbole = mdp.chars().anyMatch(c -> !Character.isLetterOrDigit(c));
        if (mdp.length() < LONGUEUR_MIN || !lettre || !chiffre) return 1;
        int score = 2;
        if (casse) score++;
        if (symbole || mdp.length() >= 12) score++;
        return score;
    }
}
