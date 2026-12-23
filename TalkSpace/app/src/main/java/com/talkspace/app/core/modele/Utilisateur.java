package com.talkspace.app.core.modele;

/** Un compte TalkSpace, sans aucune donnée d'authentification. */
public final class Utilisateur {
    public final long id;
    public final String nom;
    public final String prenom;
    public final String email;
    public final String bio;
    public final String statut;
    public final String dateNaissance;
    public final String photoUri;
    public final boolean activiteVisible;
    public final long derniereActivite;
    public final boolean demo;

    public Utilisateur(long id, String nom, String prenom, String email, String bio, String statut,
                       String dateNaissance, String photoUri, boolean activiteVisible,
                       long derniereActivite, boolean demo) {
        this.id = id;
        this.nom = nom;
        this.prenom = prenom;
        this.email = email;
        this.bio = bio;
        this.statut = statut;
        this.dateNaissance = dateNaissance;
        this.photoUri = photoUri;
        this.activiteVisible = activiteVisible;
        this.derniereActivite = derniereActivite;
        this.demo = demo;
    }

    public String nomComplet() {
        return (prenom + " " + nom).trim();
    }
}
