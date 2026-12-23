package com.talkspace.app.accueil;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.talkspace.app.R;
import com.talkspace.app.core.modele.Utilisateur;
import com.talkspace.app.core.ui.AvatarView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** Liste de personnes, avec cases à cocher si un ensemble de sélection est fourni. */
public class ContactAdapter extends RecyclerView.Adapter<ContactAdapter.Ligne> {

    private List<Utilisateur> contacts = Collections.emptyList();
    private final Set<Long> selection;
    private final Consumer<Utilisateur> action;

    public ContactAdapter(Set<Long> selection, Consumer<Utilisateur> action) {
        this.selection = selection;
        this.action = action;
    }

    public void afficher(List<Utilisateur> liste) {
        contacts = new ArrayList<>(liste);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Ligne onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return new Ligne(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_contact, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Ligne l, int position) {
        Utilisateur u = contacts.get(position);
        l.avatar.afficher(u.nomComplet(), u.photoUri);
        l.nom.setText(u.nomComplet());
        l.detail.setText(u.bio.isEmpty() ? u.statut : u.statut + " · " + u.bio);
        l.choix.setVisibility(selection == null ? View.GONE : View.VISIBLE);
        l.choix.setChecked(selection != null && selection.contains(u.id));
        l.itemView.setOnClickListener(v -> {
            if (selection != null) {
                if (!selection.remove(u.id)) selection.add(u.id);
                l.choix.setChecked(selection.contains(u.id));
            }
            action.accept(u);
        });
    }

    @Override
    public int getItemCount() {
        return contacts.size();
    }

    static class Ligne extends RecyclerView.ViewHolder {
        final AvatarView avatar;
        final TextView nom;
        final TextView detail;
        final CompoundButton choix;

        Ligne(View v) {
            super(v);
            avatar = v.findViewById(R.id.avatar);
            nom = v.findViewById(R.id.nom);
            detail = v.findViewById(R.id.detail);
            choix = v.findViewById(R.id.choix);
        }
    }
}
