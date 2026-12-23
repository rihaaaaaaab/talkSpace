package com.talkspace.app.core.modele;

public final class OptionSondage {
    public final long id;
    public final String libelle;
    public final int votes;
    public final boolean monVote;

    public OptionSondage(long id, String libelle, int votes, boolean monVote) {
        this.id = id;
        this.libelle = libelle;
        this.votes = votes;
        this.monVote = monVote;
    }
}
