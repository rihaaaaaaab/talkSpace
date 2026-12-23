package com.talkspace.app.profil;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.talkspace.app.R;
import com.talkspace.app.chat.FavorisActivity;
import com.talkspace.app.core.BaseFragment;
import com.talkspace.app.core.db.UtilisateurDao;
import com.talkspace.app.core.modele.Utilisateur;
import com.talkspace.app.core.ui.AvatarView;
import com.talkspace.app.core.ui.Dialogues;
import com.talkspace.app.rappels.ParametresActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class ProfilFragment extends BaseFragment {

    public ProfilFragment() {
        super(R.layout.fragment_profil);
    }

    @Override
    public void onViewCreated(@NonNull View vue, @Nullable Bundle etat) {
        vue.findViewById(R.id.modifier).setOnClickListener(v -> ouvrir(EditerProfilActivity.class));
        vue.findViewById(R.id.favoris).setOnClickListener(v -> ouvrir(FavorisActivity.class));
        vue.findViewById(R.id.parametres).setOnClickListener(v -> ouvrir(ParametresActivity.class));
        vue.findViewById(R.id.a_propos).setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.a_propos)
                .setMessage(R.string.a_propos_texte)
                .setPositiveButton(R.string.fermer, null)
                .show());
        vue.findViewById(R.id.deconnexion).setOnClickListener(v -> Dialogues.confirmer(requireContext(),
                getString(R.string.deconnexion), getString(R.string.deconnexion_question),
                R.string.deconnexion, () -> {
                    ecran().session().fermer();
                    ecran().ouvrirConnexion();
                }));
    }

    private void ouvrir(Class<?> ecran) {
        startActivity(new Intent(requireContext(), ecran));
    }

    @Override
    protected void rafraichir() {
        UtilisateurDao dao = new UtilisateurDao(requireContext());
        long moi = moi();
        charger(() -> new Object[]{dao.parId(moi), dao.statistiques(moi)}, r -> {
            Utilisateur u = (Utilisateur) r[0];
            int[] stats = (int[]) r[1];
            if (u == null) return;
            View vue = requireView();
            ((AvatarView) vue.findViewById(R.id.avatar)).afficher(u.nomComplet(), u.photoUri);
            texte(R.id.nom, u.nomComplet());
            texte(R.id.email, u.email);
            texte(R.id.statut, u.statut);
            texte(R.id.bio, u.bio);
            vue.findViewById(R.id.bio).setVisibility(u.bio.isEmpty() ? View.GONE : View.VISIBLE);
            texte(R.id.stat_discussions, String.valueOf(stats[0]));
            texte(R.id.stat_messages, String.valueOf(stats[1]));
            texte(R.id.stat_groupes, String.valueOf(stats[2]));
            texte(R.id.stat_favoris, String.valueOf(stats[3]));
        });
    }

    private void texte(int id, String valeur) {
        ((TextView) requireView().findViewById(id)).setText(valeur);
    }
}
