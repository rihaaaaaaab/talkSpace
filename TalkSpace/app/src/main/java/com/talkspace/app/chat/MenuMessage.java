package com.talkspace.app.chat;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;

import com.talkspace.app.R;
import com.talkspace.app.accueil.ConversationDao;
import com.talkspace.app.core.modele.Conversation;
import com.talkspace.app.core.modele.Message;
import com.talkspace.app.core.ui.Dialogues;
import com.talkspace.app.core.ui.Feuille;
import com.talkspace.app.core.util.Evenements;
import com.talkspace.app.core.util.Fichiers;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

/** Menu d'un appui long sur un message : réagir, répondre, transférer, modifier, supprimer... */
class MenuMessage {

    private static final String[] REACTIONS = {"👍", "❤️", "😂", "😮", "🙏", "🎉"};

    private final ChatActivity ecran;
    private final Conversation conversation;
    private final MessageDao dao;
    private final long moi;

    MenuMessage(ChatActivity ecran, Conversation conversation, MessageDao dao) {
        this.ecran = ecran;
        this.conversation = conversation;
        this.dao = dao;
        this.moi = ecran.moi();
    }

    void ouvrir(Message m) {
        boolean auteure = m.expediteurId == moi;
        Feuille f = new Feuille(ecran, Message.apercu(m.type, m.contenu, false))
                .reactions(REACTIONS, m.maReaction, emoji -> ecran.ecrire(() -> dao.reagir(m.id, moi, emoji)))
                .option(R.drawable.ic_repondre, R.string.repondre, () -> ecran.repondre(m))
                .option(R.drawable.ic_favori, m.favori ? R.string.retirer_favori : R.string.ajouter_favori,
                        () -> ecran.ecrire(() -> dao.basculerFavori(m.id, moi)));
        if (!Message.SONDAGE.equals(m.type)) {
            f.option(R.drawable.ic_transferer, R.string.transferer, () -> transferer(m));
        }
        if (Message.TEXTE.equals(m.type)) {
            f.option(R.drawable.ic_copier, R.string.copier, () -> copier(m));
        }
        f.option(R.drawable.ic_partager, R.string.partager, () -> partager(m));
        if (auteure && Message.TEXTE.equals(m.type)) {
            f.option(R.drawable.ic_modifier, R.string.modifier, () -> ecran.modifier(m));
        }
        if (auteure || (conversation.estGroupe() && conversation.admin)) {
            f.option(R.drawable.ic_supprimer, R.string.supprimer, () -> Dialogues.confirmer(ecran,
                    ecran.getString(R.string.supprimer_message), ecran.getString(R.string.supprimer_message_question),
                    R.string.supprimer, () -> supprimer(m)));
        }
        f.afficher();
    }

    private void copier(Message m) {
        ecran.getSystemService(ClipboardManager.class)
                .setPrimaryClip(ClipData.newPlainText("TalkSpace", m.contenu));
        ecran.message(R.string.copie);
    }

    private void partager(Message m) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        if (m.mediaUri.isEmpty()) {
            intent.setType("text/plain").putExtra(Intent.EXTRA_TEXT, m.contenu);
        } else {
            PiecesJointes.joindre(ecran, intent, m.mediaUri);
        }
        ecran.startActivity(Intent.createChooser(intent, ecran.getString(R.string.partager)));
    }

    private void supprimer(Message m) {
        Context app = ecran.getApplicationContext();
        ecran.ecrire(() -> {
            String fichier = dao.supprimer(m.id, moi);
            Fichiers.supprimer(app, fichier);
        });
    }

    private void transferer(Message m) {
        ConversationDao conversations = new ConversationDao(ecran);
        ecran.charger(() -> conversations.lister(moi, ConversationDao.Filtre.TOUTES, ""), liste -> {
            String[] titres = new String[liste.size()];
            for (int i = 0; i < titres.length; i++) titres[i] = liste.get(i).titre;
            boolean[] choix = new boolean[titres.length];
            new MaterialAlertDialogBuilder(ecran)
                    .setTitle(R.string.transferer_a)
                    .setMultiChoiceItems(titres, choix, (d, i, coche) -> choix[i] = coche)
                    .setPositiveButton(R.string.envoyer, (d, w) -> envoyerCopies(m, liste, choix))
                    .setNegativeButton(R.string.annuler, null)
                    .show();
        });
    }

    private void envoyerCopies(Message m, List<Conversation> liste, boolean[] choix) {
        ecran.charger(() -> {
            int n = 0;
            for (int i = 0; i < choix.length; i++) {
                if (choix[i] && dao.envoyer(liste.get(i).id, moi, m.type, m.contenu, m.mediaUri, -1) != -1) n++;
            }
            return n;
        }, n -> {
            if (n > 0) ecran.message(R.string.transfere);
            Evenements.donneesModifiees();
        });
    }
}
