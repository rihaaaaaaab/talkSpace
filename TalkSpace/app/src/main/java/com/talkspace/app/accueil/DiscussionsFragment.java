package com.talkspace.app.accueil;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.talkspace.app.R;
import com.talkspace.app.accueil.ConversationDao.Filtre;
import com.talkspace.app.chat.ChatActivity;
import com.talkspace.app.core.BaseFragment;
import com.talkspace.app.core.modele.Conversation;
import com.talkspace.app.core.ui.Dialogues;
import com.talkspace.app.core.ui.Feuille;
import com.talkspace.app.core.ui.Saisie;
import com.talkspace.app.groupes.GroupeDao;
import com.talkspace.app.groupes.NouveauGroupeActivity;
import com.google.android.material.chip.ChipGroup;

public class DiscussionsFragment extends BaseFragment {

    private DiscussionAdapter adapter;
    private Filtre filtre = Filtre.TOUTES;
    private String recherche = "";

    public DiscussionsFragment() {
        super(R.layout.fragment_discussions);
    }

    @Override
    public void onViewCreated(@NonNull View vue, @Nullable Bundle etat) {
        adapter = new DiscussionAdapter(
                c -> startActivity(ChatActivity.intent(requireContext(), c.id)), this::ouvrirMenu);
        ((RecyclerView) vue.findViewById(R.id.liste)).setAdapter(adapter);

        Saisie.ecouter((TextView) vue.findViewById(R.id.recherche), t -> {
            recherche = t;
            if (isResumed()) rafraichir();
        });
        ((ChipGroup) vue.findViewById(R.id.filtres)).setOnCheckedStateChangeListener((groupe, ids) -> {
            filtre = filtre(ids.isEmpty() ? R.id.filtre_toutes : ids.get(0));
            if (isResumed()) rafraichir();
        });
        vue.findViewById(R.id.ajouter).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NouveauGroupeActivity.class)));
    }

    private static Filtre filtre(int puce) {
        if (puce == R.id.filtre_non_lues) return Filtre.NON_LUES;
        if (puce == R.id.filtre_privees) return Filtre.PRIVEES;
        if (puce == R.id.filtre_groupes) return Filtre.GROUPES;
        if (puce == R.id.filtre_archivees) return Filtre.ARCHIVEES;
        return Filtre.TOUTES;
    }

    @Override
    protected void rafraichir() {
        ConversationDao dao = new ConversationDao(requireContext());
        long moi = moi();
        Filtre f = filtre;
        String r = recherche;
        charger(() -> dao.lister(moi, f, r), liste -> {
            // Une recherche plus récente a pu être lancée entre-temps.
            if (f != filtre || !r.equals(recherche)) return;
            adapter.submitList(liste);
            requireView().findViewById(R.id.vide).setVisibility(liste.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    private void ouvrirMenu(Conversation c) {
        ConversationDao dao = new ConversationDao(requireContext());
        long moi = moi();
        Feuille feuille = new Feuille(requireContext(), c.titre)
                .option(R.drawable.ic_epingle, c.epinglee ? R.string.detacher : R.string.epingler,
                        () -> ecran().ecrire(() -> dao.epingler(c.id, moi, !c.epinglee)))
                .option(c.muette ? R.drawable.ic_rappel : R.drawable.ic_sourdine,
                        c.muette ? R.string.sourdine_desactiver : R.string.sourdine_activer,
                        () -> ecran().ecrire(() -> dao.rendreMuette(c.id, moi, !c.muette)))
                .option(R.drawable.ic_archiver, c.archivee ? R.string.desarchiver : R.string.archiver,
                        () -> ecran().ecrire(() -> dao.archiver(c.id, moi, !c.archivee)));
        if (c.estGroupe()) {
            GroupeDao groupes = new GroupeDao(requireContext());
            feuille.option(R.drawable.ic_quitter, R.string.quitter_groupe, () -> Dialogues.confirmer(
                    requireContext(), getString(R.string.quitter_groupe), getString(R.string.quitter_question, c.titre),
                    R.string.quitter, () -> ecran().ecrire(() -> groupes.quitter(c.id, moi))));
        } else {
            feuille.option(R.drawable.ic_supprimer, R.string.supprimer_discussion, () -> Dialogues.confirmer(
                    requireContext(), getString(R.string.supprimer_discussion), getString(R.string.supprimer_discussion_question),
                    R.string.supprimer, () -> ecran().ecrire(() -> dao.supprimerPourMoi(c.id, moi))));
        }
        feuille.afficher();
    }
}
