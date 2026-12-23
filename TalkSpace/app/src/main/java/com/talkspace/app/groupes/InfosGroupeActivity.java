package com.talkspace.app.groupes;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.talkspace.app.R;
import com.talkspace.app.accueil.ConversationDao;
import com.talkspace.app.accueil.MainActivity;
import com.talkspace.app.chat.ChatActivity;
import com.talkspace.app.core.BaseActivity;
import com.talkspace.app.core.db.UtilisateurDao;
import com.talkspace.app.core.modele.Conversation;
import com.talkspace.app.core.modele.Membre;
import com.talkspace.app.core.modele.Utilisateur;
import com.talkspace.app.core.ui.AvatarView;
import com.talkspace.app.core.ui.Dialogues;
import com.talkspace.app.core.ui.Feuille;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

/** Membres, rôles et réglages d'un groupe. Les actions d'administration ne sont visibles que par une admin. */
public class InfosGroupeActivity extends BaseActivity {

    private long id;
    private GroupeDao dao;
    private Conversation groupe;
    private List<Membre> membres = new ArrayList<>();

    @Override
    protected void onCreate(Bundle etat) {
        super.onCreate(etat);
        if (sessionAbsente()) return;
        setContentView(R.layout.activity_infos_groupe);
        id = getIntent().getLongExtra(ChatActivity.DISCUSSION, -1);
        dao = new GroupeDao(this);
        findViewById(R.id.modifier).setOnClickListener(v -> modifier());
        findViewById(R.id.ajouter).setOnClickListener(v -> ajouter());
        findViewById(R.id.sondage).setOnClickListener(v -> SaisieSondage.ouvrir(this, id));
        findViewById(R.id.quitter).setOnClickListener(v -> quitter());
    }

    @Override
    protected void rafraichir() {
        if (dao == null) return;
        ConversationDao conversations = new ConversationDao(this);
        long moi = moi();
        charger(() -> new Object[]{conversations.parId(id, moi), dao.membres(id)}, r -> {
            groupe = (Conversation) r[0];
            if (groupe == null) {
                finish();
                return;
            }
            @SuppressWarnings("unchecked") List<Membre> liste = (List<Membre>) r[1];
            membres = liste;
            afficher();
        });
    }

    private void afficher() {
        ((AvatarView) findViewById(R.id.avatar)).afficher(groupe.titre, groupe.photoUri);
        ((TextView) findViewById(R.id.titre)).setText(groupe.titre);
        TextView description = findViewById(R.id.description);
        description.setText(groupe.description);
        description.setVisibility(groupe.description.isEmpty() ? View.GONE : View.VISIBLE);
        int admin = groupe.admin ? View.VISIBLE : View.GONE;
        findViewById(R.id.modifier).setVisibility(admin);
        findViewById(R.id.ajouter).setVisibility(admin);
        ((TextView) findViewById(R.id.nombre)).setText(
                getResources().getQuantityString(R.plurals.membres, membres.size(), membres.size()));

        ViewGroup zone = findViewById(R.id.membres);
        zone.removeAllViews();
        for (Membre m : membres) {
            Utilisateur u = m.utilisateur;
            View ligne = LayoutInflater.from(this).inflate(R.layout.item_contact, zone, false);
            ((AvatarView) ligne.findViewById(R.id.avatar)).afficher(u.nomComplet(), u.photoUri);
            ((TextView) ligne.findViewById(R.id.nom)).setText(
                    u.id == moi() ? getString(R.string.vous, u.nomComplet()) : u.nomComplet());
            ((TextView) ligne.findViewById(R.id.detail)).setText(u.statut);
            TextView role = ligne.findViewById(R.id.etiquette);
            role.setText(R.string.admin);
            role.setVisibility(m.estAdmin() ? View.VISIBLE : View.GONE);
            if (u.id != moi()) ligne.setOnClickListener(v -> menu(m));
            zone.addView(ligne);
        }
    }

    private void menu(Membre m) {
        Utilisateur u = m.utilisateur;
        long moi = moi();
        ConversationDao conversations = new ConversationDao(this);
        Feuille f = new Feuille(this, u.nomComplet())
                .option(R.drawable.ic_chat, R.string.envoyer_message, () -> charger(
                        () -> conversations.ouvrirPrivee(moi, u.id),
                        c -> startActivity(ChatActivity.intent(this, c))));
        if (groupe.admin) {
            f.option(R.drawable.ic_favori, m.estAdmin() ? R.string.retirer_admin : R.string.nommer_admin,
                    () -> ecrire(() -> dao.definirRole(id, moi, u.id, m.estAdmin() ? Membre.MEMBRE : Membre.ADMIN)));
            f.option(R.drawable.ic_supprimer, R.string.retirer_membre, () -> Dialogues.confirmer(this,
                    getString(R.string.retirer_membre), getString(R.string.retirer_question, u.nomComplet()),
                    R.string.retirer, () -> ecrire(() -> dao.retirer(id, moi, u.id))));
        }
        f.afficher();
    }

    private void modifier() {
        long moi = moi();
        AlertDialog d = Dialogues.formulaire(this, R.string.modifier_groupe, R.layout.dialogue_groupe,
                R.string.enregistrer, vue -> {
                    String titre = Dialogues.lire(vue, R.id.titre);
                    if (titre.length() < 2) {
                        Dialogues.erreur(vue, R.id.bloc_titre, R.string.erreur_nom);
                        return false;
                    }
                    String description = Dialogues.lire(vue, R.id.description);
                    ecrire(() -> dao.modifier(id, moi, titre, description));
                    return true;
                });
        ((TextView) d.findViewById(R.id.titre)).setText(groupe.titre);
        ((TextView) d.findViewById(R.id.description)).setText(groupe.description);
    }

    private void ajouter() {
        UtilisateurDao utilisateurs = new UtilisateurDao(this);
        long moi = moi();
        charger(() -> utilisateurs.rechercher("", moi), tous -> {
            List<Utilisateur> absents = new ArrayList<>(tous);
            absents.removeIf(u -> membres.stream().anyMatch(m -> m.utilisateur.id == u.id));
            if (absents.isEmpty()) {
                message(R.string.tous_membres);
                return;
            }
            String[] noms = absents.stream().map(Utilisateur::nomComplet).toArray(String[]::new);
            boolean[] choix = new boolean[noms.length];
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.ajouter_membres)
                    .setMultiChoiceItems(noms, choix, (d, i, coche) -> choix[i] = coche)
                    .setPositiveButton(R.string.ajouter, (d, w) -> {
                        List<Long> ids = new ArrayList<>();
                        for (int i = 0; i < choix.length; i++) if (choix[i]) ids.add(absents.get(i).id);
                        if (!ids.isEmpty()) ecrire(() -> dao.ajouter(id, moi, ids));
                    })
                    .setNegativeButton(R.string.annuler, null)
                    .show();
        });
    }

    private void quitter() {
        if (groupe == null) return;
        long moi = moi();
        Dialogues.confirmer(this, getString(R.string.quitter_groupe),
                getString(R.string.quitter_question, groupe.titre), R.string.quitter,
                () -> charger(() -> {
                    dao.quitter(id, moi);
                    return true;
                }, ok -> {
                    startActivity(new Intent(this, MainActivity.class)
                            .setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
                    finish();
                }));
    }
}
