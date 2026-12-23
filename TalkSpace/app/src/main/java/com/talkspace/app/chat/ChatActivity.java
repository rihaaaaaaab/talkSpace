package com.talkspace.app.chat;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.talkspace.app.R;
import com.talkspace.app.accueil.ConversationDao;
import com.talkspace.app.core.BaseActivity;
import com.talkspace.app.core.db.UtilisateurDao;
import com.talkspace.app.core.modele.Conversation;
import com.talkspace.app.core.modele.Message;
import com.talkspace.app.core.modele.Utilisateur;
import com.talkspace.app.core.ui.AvatarView;
import com.talkspace.app.core.ui.Saisie;
import com.talkspace.app.core.util.Dates;
import com.talkspace.app.core.util.Evenements;
import com.talkspace.app.core.util.Taches;
import com.talkspace.app.core.util.Textes;
import com.talkspace.app.groupes.GroupeDao;
import com.talkspace.app.groupes.InfosGroupeActivity;
import com.talkspace.app.groupes.SondageDao;
import com.talkspace.app.rappels.Notifications;
import com.talkspace.app.rappels.SaisieRappel;
import com.google.android.material.appbar.MaterialToolbar;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Une discussion, privée ou de groupe. */
public class ChatActivity extends BaseActivity implements MessageAdapter.Actions {

    public static final String DISCUSSION = "conversation_id";

    private long id;
    private MessageDao dao;
    private ConversationDao conversations;
    private Conversation conversation;
    private Utilisateur interlocuteur;
    private List<Message> messages = Collections.emptyList();

    private MaterialToolbar barre;
    private RecyclerView liste;
    private LinearLayoutManager disposition;
    private MessageAdapter adapter;
    private TextView saisie;
    private TextView recherche;
    private PiecesJointes pieces;

    private Message reponseA;
    private Message enModification;
    private boolean premierAffichage = true;
    /** Réponse ou modification en cours avant une rotation de l'écran, ou -1. */
    private long reponseARestaurer = -1;
    private long modificationARestaurer = -1;

    public static Intent intent(Context context, long discussion) {
        return new Intent(context, ChatActivity.class).putExtra(DISCUSSION, discussion);
    }

    @Override
    protected void onCreate(Bundle etat) {
        super.onCreate(etat);
        // Doit précéder toute sortie anticipée : Android exige cet enregistrement dans onCreate.
        pieces = new PiecesJointes(this, etat, this::envoyer);
        if (sessionAbsente()) return;
        setContentView(R.layout.activity_chat);
        id = getIntent().getLongExtra(DISCUSSION, -1);
        if (etat != null) {
            reponseARestaurer = etat.getLong("reponse", -1);
            modificationARestaurer = etat.getLong("modification", -1);
        }
        dao = new MessageDao(this);
        conversations = new ConversationDao(this);

        barre = findViewById(R.id.barre);
        barre.setOnMenuItemClickListener(this::menu);
        liste = findViewById(R.id.liste);
        disposition = new LinearLayoutManager(this);
        disposition.setStackFromEnd(true);
        liste.setLayoutManager(disposition);
        adapter = new MessageAdapter(moi(), this);
        liste.setAdapter(adapter);
        // Le clavier réduit la liste : on garde le dernier message visible.
        liste.addOnLayoutChangeListener((v, g, h, d, b, og, oh, od, ob) -> {
            if (b < ob && adapter.getItemCount() > 0) {
                liste.post(() -> liste.scrollToPosition(adapter.getItemCount() - 1));
            }
        });

        saisie = findViewById(R.id.message);
        recherche = findViewById(R.id.recherche);
        Saisie.ecouter(recherche, t -> afficherMessages(false));
        findViewById(R.id.envoyer).setOnClickListener(v -> valider());
        findViewById(R.id.joindre).setOnClickListener(v -> {
            if (conversation != null) pieces.proposer(conversation, saisie);
        });
        findViewById(R.id.contexte_fermer).setOnClickListener(v -> {
            if (enModification != null) saisie.setText("");
            effacerContexte();
        });

        long moi = moi();
        charger(() -> java.util.Optional.ofNullable(conversations.parId(id, moi)), c -> {
            if (!c.isPresent()) {
                message(R.string.discussion_introuvable);
                finish();
            } else if (etat == null && saisie.length() == 0) {
                saisie.setText(c.get().brouillon);
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle etat) {
        super.onSaveInstanceState(etat);
        pieces.sauvegarder(etat);
        etat.putLong("reponse", reponseA == null ? reponseARestaurer : reponseA.id);
        etat.putLong("modification", enModification == null ? modificationARestaurer : enModification.id);
    }

    @Override
    protected void onResume() {
        super.onResume();
        Notifications.discussionVisible = id;
        Notifications.effacerMessage(this, id);
    }

    @Override
    protected void onPause() {
        Notifications.discussionVisible = -1;
        if (conversation != null && enModification == null) {
            String brouillon = saisie.getText().toString().trim();
            long moi = moi();
            if (!brouillon.equals(conversation.brouillon)) {
                Taches.base(() -> conversations.enregistrerBrouillon(id, moi, brouillon));
            }
        }
        super.onPause();
    }

    @Override
    protected void rafraichir() {
        if (dao == null) return;
        long moi = moi();
        UtilisateurDao utilisateurs = new UtilisateurDao(this);
        GroupeDao groupes = new GroupeDao(this);
        charger(() -> {
            Conversation c = conversations.parId(id, moi);
            if (c == null) return new Object[]{null, null, null, 0};
            dao.marquerLue(id, moi);
            return new Object[]{c, dao.charger(id, moi),
                    c.estGroupe() ? null : utilisateurs.parId(c.autreId),
                    c.estGroupe() ? groupes.membres(id).size() : 2};
        }, r -> {
            if (r[0] == null) {
                finish();
                return;
            }
            conversation = (Conversation) r[0];
            interlocuteur = (Utilisateur) r[2];
            @SuppressWarnings("unchecked") List<Message> recus = (List<Message>) r[1];
            boolean nouveau = recus.size() > messages.size();
            messages = recus;
            restaurerContexte();
            afficherEntete((int) r[3]);
            afficherMessages(nouveau);
        });
    }

    private void restaurerContexte() {
        for (Message m : messages) {
            if (m.id == reponseARestaurer) {
                repondre(m);
            } else if (m.id == modificationARestaurer) {
                String texte = saisie.getText().toString();
                modifier(m);
                saisie.setText(texte);
            }
        }
        reponseARestaurer = -1;
        modificationARestaurer = -1;
    }

    private void afficherEntete(int membres) {
        ((AvatarView) findViewById(R.id.avatar)).afficher(conversation.titre, conversation.photoUri);
        ((TextView) findViewById(R.id.titre)).setText(conversation.titre);
        String detail;
        if (conversation.estGroupe()) {
            detail = getResources().getQuantityString(R.plurals.membres, membres, membres);
        } else if (interlocuteur.activiteVisible && interlocuteur.derniereActivite > 0) {
            detail = getString(R.string.statut_et_activite, interlocuteur.statut,
                    Dates.complet(interlocuteur.derniereActivite, System.currentTimeMillis()));
        } else {
            detail = interlocuteur.statut;
        }
        ((TextView) findViewById(R.id.sous_titre)).setText(detail);
        View entete = findViewById(R.id.entete);
        if (conversation.estGroupe()) {
            entete.setOnClickListener(v -> ouvrirInfos());
        } else {
            entete.setClickable(false);
        }
        barre.getMenu().findItem(R.id.action_infos).setVisible(conversation.estGroupe());
        barre.getMenu().findItem(R.id.action_sourdine).setTitle(
                conversation.muette ? R.string.sourdine_desactiver : R.string.sourdine_activer);
    }

    /** Insère un séparateur à chaque changement de jour et applique la recherche. */
    private void afficherMessages(boolean allerEnBas) {
        String filtre = recherche.getVisibility() == View.VISIBLE ? recherche.getText().toString().trim() : "";
        List<MessageAdapter.Ligne> lignes = new ArrayList<>();
        long maintenant = System.currentTimeMillis();
        long precedent = 0;
        for (Message m : messages) {
            if (!filtre.isEmpty() && (m.supprime || !Textes.contient(m.contenu, filtre))) continue;
            if (precedent == 0 || !Dates.memeJour(precedent, m.horodatage)) {
                lignes.add(new MessageAdapter.Ligne(Dates.jour(m.horodatage, maintenant)));
            }
            precedent = m.horodatage;
            lignes.add(new MessageAdapter.Ligne(m));
        }
        TextView vide = findViewById(R.id.vide);
        vide.setText(filtre.isEmpty() ? R.string.vide_messages : R.string.aucun_resultat);
        vide.setVisibility(lignes.isEmpty() ? View.VISIBLE : View.GONE);
        adapter.definirGroupe(conversation != null && conversation.estGroupe());
        adapter.submitList(lignes, () -> {
            if (lignes.isEmpty()) return;
            if (premierAffichage || (allerEnBas && filtre.isEmpty())) {
                premierAffichage = false;
                liste.scrollToPosition(lignes.size() - 1);
            }
        });
    }

    private boolean menu(MenuItem item) {
        if (conversation == null) return true;
        int action = item.getItemId();
        if (action == R.id.action_rechercher) {
            boolean ouvrir = recherche.getVisibility() != View.VISIBLE;
            recherche.setVisibility(ouvrir ? View.VISIBLE : View.GONE);
            recherche.setText("");
            if (ouvrir) recherche.requestFocus();
            afficherMessages(!ouvrir);
        } else if (action == R.id.action_infos) {
            ouvrirInfos();
        } else if (action == R.id.action_sourdine) {
            boolean muette = !conversation.muette;
            long moi = moi();
            ecrire(() -> conversations.rendreMuette(id, moi, muette));
        } else if (action == R.id.action_rappel) {
            SaisieRappel.ouvrir(this, id, conversation.titre);
        }
        return true;
    }

    private void ouvrirInfos() {
        startActivity(new Intent(this, InfosGroupeActivity.class).putExtra(DISCUSSION, id));
    }

    // ---- Envoi ----

    private void valider() {
        String texte = saisie.getText().toString().trim();
        if (texte.isEmpty() || conversation == null) return;
        saisie.setText("");
        if (enModification != null) {
            long message = enModification.id;
            long moi = moi();
            effacerContexte();
            ecrire(() -> dao.modifier(message, moi, texte));
        } else {
            envoyer(Message.TEXTE, texte, "");
        }
    }

    private void envoyer(String type, String contenu, String media) {
        long moi = moi();
        long cite = reponseA == null ? -1 : reponseA.id;
        effacerContexte();
        charger(() -> dao.envoyer(id, moi, type, contenu, media, cite), nouveau -> {
            if (nouveau == -1) {
                message(R.string.envoi_impossible);
                return;
            }
            Evenements.donneesModifiees();
            if (interlocuteur != null && interlocuteur.demo && session.reponsesDemo()) {
                ReponsesDemo.programmer(getApplicationContext(), id, interlocuteur, moi);
            }
        });
    }

    private void afficherContexte(String titre, String texte) {
        findViewById(R.id.contexte).setVisibility(View.VISIBLE);
        ((TextView) findViewById(R.id.contexte_titre)).setText(titre);
        ((TextView) findViewById(R.id.contexte_texte)).setText(texte);
        saisie.requestFocus();
    }

    private void effacerContexte() {
        reponseA = null;
        enModification = null;
        findViewById(R.id.contexte).setVisibility(View.GONE);
    }

    // ---- Actions demandées par la liste (MessageAdapter.Actions) ----

    @Override
    public void menuMessage(Message m) {
        if (conversation != null) new MenuMessage(this, conversation, dao).ouvrir(m);
    }

    void repondre(Message m) {
        if (enModification != null) saisie.setText("");
        effacerContexte();
        reponseA = m;
        afficherContexte(getString(R.string.reponse_a, m.expediteurNom),
                Message.apercu(m.type, m.contenu, false));
    }

    void modifier(Message m) {
        effacerContexte();
        enModification = m;
        afficherContexte(getString(R.string.modification), m.contenu);
        saisie.setText(m.contenu);
        if (saisie instanceof android.widget.EditText) {
            ((android.widget.EditText) saisie).setSelection(saisie.length());
        }
    }

    @Override
    public void ouvrirImage(Message m) {
        startActivity(new Intent(this, ImageActivity.class).putExtra(ImageActivity.ADRESSE, m.mediaUri));
    }

    @Override
    public void ouvrirFichier(Message m) {
        PiecesJointes.ouvrir(this, m);
    }

    @Override
    public void voter(Message m, long option) {
        SondageDao sondages = new SondageDao(this);
        long moi = moi();
        ecrire(() -> sondages.voter(m.id, moi, option));
    }

    @Override
    public void allerA(long message) {
        List<MessageAdapter.Ligne> lignes = adapter.getCurrentList();
        for (int i = 0; i < lignes.size(); i++) {
            if (lignes.get(i).message != null && lignes.get(i).message.id == message) {
                liste.smoothScrollToPosition(i);
                return;
            }
        }
    }
}
