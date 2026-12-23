package com.talkspace.app.core.modele;

/** Une discussion telle que la voit un participant donné (titre, épingle, sourdine...). */
public final class Conversation {
    public static final String PRIVE = "PRIVE";
    public static final String GROUPE = "GROUPE";

    public long id;
    public String type;
    public String titre;
    public String description;
    public String photoUri;
    /** Identifiant de l'interlocuteur pour une discussion privée, -1 pour un groupe. */
    public long autreId = -1;
    public boolean epinglee;
    public boolean archivee;
    public boolean muette;
    public String brouillon = "";
    public boolean admin;

    public int nonLus;
    public long dernierHorodatage;
    public String apercu = "";

    public boolean estGroupe() {
        return GROUPE.equals(type);
    }
}
