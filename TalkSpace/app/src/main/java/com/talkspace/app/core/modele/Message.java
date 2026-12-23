package com.talkspace.app.core.modele;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Un message prêt à être affiché, avec ses réactions, sa citation et son sondage éventuel. */
public final class Message {
    public static final String TEXTE = "TEXTE";
    public static final String IMAGE = "IMAGE";
    public static final String FICHIER = "FICHIER";
    public static final String SYSTEME = "SYSTEME";
    public static final String SONDAGE = "SONDAGE";

    public long id;
    public long conversationId;
    public String conversationTitre = "";
    public long expediteurId;
    public String expediteurNom;
    public String type;
    public String contenu;
    public String mediaUri;
    public long horodatage;
    public boolean modifie;
    public boolean supprime;
    public boolean favori;
    /** Vrai lorsque tous les autres participants ont ouvert la discussion depuis l'envoi. */
    public boolean lu;

    public long reponseId = -1;
    public String reponseAuteur;
    public String reponseExtrait;

    /** Emoji -> nombre de personnes. */
    public final Map<String, Integer> reactions = new LinkedHashMap<>();
    public String maReaction;
    public final List<OptionSondage> options = new ArrayList<>();

    /** Résumé de tout ce qui est visible : sert à ne redessiner que les messages modifiés. */
    public String empreinte() {
        StringBuilder sb = new StringBuilder()
                .append(contenu).append('|').append(mediaUri).append('|').append(modifie)
                .append(supprime).append(favori).append(lu).append('|').append(expediteurNom)
                .append('|').append(reponseExtrait).append('|').append(reactions).append(maReaction);
        for (OptionSondage o : options) {
            sb.append('|').append(o.libelle).append(o.votes).append(o.monVote);
        }
        return sb.toString();
    }

    /** Texte court utilisé dans la liste des discussions, les citations et les notifications. */
    public static String apercu(String type, String contenu, boolean supprime) {
        if (supprime) return "Message supprimé";
        if (IMAGE.equals(type)) return contenu == null || contenu.isEmpty() ? "Photo" : "Photo : " + contenu;
        if (FICHIER.equals(type)) return "Fichier : " + contenu;
        if (SONDAGE.equals(type)) return "Sondage : " + contenu;
        return contenu == null ? "" : contenu;
    }
}
