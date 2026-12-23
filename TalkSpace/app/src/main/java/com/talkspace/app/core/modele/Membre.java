package com.talkspace.app.core.modele;

public final class Membre {
    public static final String ADMIN = "ADMIN";
    public static final String MEMBRE = "MEMBRE";

    public final Utilisateur utilisateur;
    public final String role;

    public Membre(Utilisateur utilisateur, String role) {
        this.utilisateur = utilisateur;
        this.role = role;
    }

    public boolean estAdmin() {
        return ADMIN.equals(role);
    }
}
