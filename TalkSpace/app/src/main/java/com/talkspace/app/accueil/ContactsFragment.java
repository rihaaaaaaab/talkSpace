package com.talkspace.app.accueil;

import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.talkspace.app.R;
import com.talkspace.app.chat.ChatActivity;
import com.talkspace.app.core.BaseFragment;
import com.talkspace.app.core.db.UtilisateurDao;
import com.talkspace.app.core.modele.Utilisateur;
import com.talkspace.app.core.ui.Dialogues;
import com.talkspace.app.core.ui.Saisie;
import com.talkspace.app.core.util.Evenements;
import com.talkspace.app.core.util.Taches;
import com.google.android.material.appbar.MaterialToolbar;

public class ContactsFragment extends BaseFragment {

    private ContactAdapter adapter;
    private String recherche = "";

    public ContactsFragment() {
        super(R.layout.fragment_contacts);
    }

    @Override
    public void onViewCreated(@NonNull View vue, @Nullable Bundle etat) {
        adapter = new ContactAdapter(null, this::ecrireA);
        ((RecyclerView) vue.findViewById(R.id.liste)).setAdapter(adapter);
        Saisie.ecouter((TextView) vue.findViewById(R.id.recherche), t -> {
            recherche = t;
            if (isResumed()) rafraichir();
        });
        ((MaterialToolbar) vue.findViewById(R.id.barre)).setOnMenuItemClickListener(item -> {
            Dialogues.confirmer(requireContext(), getString(R.string.importer_contacts),
                    getString(R.string.importer_explication), R.string.importer, this::importer);
            return true;
        });
    }

    @Override
    protected void rafraichir() {
        UtilisateurDao dao = new UtilisateurDao(requireContext());
        long moi = moi();
        String r = recherche;
        charger(() -> dao.rechercher(r, moi), liste -> {
            if (!r.equals(recherche)) return;
            adapter.afficher(liste);
            requireView().findViewById(R.id.vide).setVisibility(liste.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    private void ecrireA(Utilisateur u) {
        ConversationDao dao = new ConversationDao(requireContext());
        long moi = moi();
        charger(() -> dao.ouvrirPrivee(moi, u.id),
                id -> startActivity(ChatActivity.intent(requireContext(), id)));
    }

    private void importer() {
        View progression = requireView().findViewById(R.id.progression);
        progression.setVisibility(View.VISIBLE);
        Context app = requireContext().getApplicationContext();
        Taches.media(() -> ImportContacts.executer(new UtilisateurDao(app)), nombre -> {
            progression.setVisibility(View.GONE);
            Toast.makeText(app, app.getResources().getQuantityString(R.plurals.contacts_importes, nombre, nombre),
                    Toast.LENGTH_SHORT).show();
            Evenements.donneesModifiees();
        }, e -> {
            progression.setVisibility(View.GONE);
            Toast.makeText(app, R.string.import_impossible, Toast.LENGTH_LONG).show();
        });
    }
}
