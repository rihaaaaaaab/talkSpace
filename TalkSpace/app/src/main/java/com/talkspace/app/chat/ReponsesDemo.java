package com.talkspace.app.chat;

import android.content.Context;

import com.talkspace.app.accueil.ConversationDao;
import com.talkspace.app.core.modele.Conversation;
import com.talkspace.app.core.modele.Message;
import com.talkspace.app.core.modele.Utilisateur;
import com.talkspace.app.core.util.Evenements;
import com.talkspace.app.core.util.Session;
import com.talkspace.app.core.util.Taches;
import com.talkspace.app.rappels.Notifications;

/**
 * Réponses automatiques des comptes de démonstration, pour présenter les accusés de lecture
 * et les notifications avec un seul téléphone. Désactivées par défaut dans les paramètres.
 */
final class ReponsesDemo {

    private static final String[] TEXTES = {
            "(Réponse automatique) Bien reçu, merci !",
            "(Réponse automatique) D'accord, je regarde ça.",
            "(Réponse automatique) Super, on en parle au prochain cours.",
    };

    private ReponsesDemo() {
    }

    static void programmer(Context app, long discussion, Utilisateur auteure, long destinataire) {
        Taches.plusTard(() -> {
            // La personne a pu se déconnecter ou couper l'option pendant l'attente.
            Session session = new Session(app);
            if (session.utilisateurId() != destinataire || !session.reponsesDemo()) return;
            MessageDao dao = new MessageDao(app);
            Taches.base(() -> {
                String texte = TEXTES[(int) (System.currentTimeMillis() / 1000 % TEXTES.length)];
                dao.marquerLue(discussion, auteure.id);
                dao.envoyer(discussion, auteure.id, Message.TEXTE, texte, "", -1);
                Conversation c = new ConversationDao(app).parId(discussion, destinataire);
                return new Object[]{texte, c};
            }, r -> {
                Conversation c = (Conversation) r[1];
                if (c != null && !c.muette) {
                    Notifications.message(app, discussion, auteure.nomComplet(), (String) r[0]);
                }
                Evenements.donneesModifiees();
            }, e -> { });
        }, 2500);
    }
}
