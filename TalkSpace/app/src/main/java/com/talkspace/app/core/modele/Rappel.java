package com.talkspace.app.core.modele;

public final class Rappel {
    public final long id;
    public final long utilisateurId;
    public final String titre;
    public final long echeance;
    /** Discussion liée, ou -1. */
    public final long conversationId;
    public final boolean termine;

    public Rappel(long id, long utilisateurId, String titre, long echeance,
                  long conversationId, boolean termine) {
        this.id = id;
        this.utilisateurId = utilisateurId;
        this.titre = titre;
        this.echeance = echeance;
        this.conversationId = conversationId;
        this.termine = termine;
    }
}
