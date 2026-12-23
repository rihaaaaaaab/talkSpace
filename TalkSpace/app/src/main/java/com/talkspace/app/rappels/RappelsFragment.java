package com.talkspace.app.rappels;

import android.content.Context;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.talkspace.app.R;
import com.talkspace.app.chat.ChatActivity;
import com.talkspace.app.core.BaseFragment;
import com.talkspace.app.core.modele.Rappel;
import com.talkspace.app.core.util.Dates;

import java.util.Collections;
import java.util.List;

public class RappelsFragment extends BaseFragment {

    private final Adaptateur adapter = new Adaptateur();

    public RappelsFragment() {
        super(R.layout.fragment_rappels);
    }

    @Override
    public void onViewCreated(@NonNull View vue, @Nullable Bundle etat) {
        ((RecyclerView) vue.findViewById(R.id.liste)).setAdapter(adapter);
        vue.findViewById(R.id.ajouter).setOnClickListener(v -> SaisieRappel.ouvrir(ecran(), -1, ""));
    }

    @Override
    protected void rafraichir() {
        RappelDao dao = new RappelDao(requireContext());
        long moi = moi();
        charger(() -> dao.lister(moi), liste -> {
            adapter.rappels = liste;
            adapter.notifyDataSetChanged();
            requireView().findViewById(R.id.vide).setVisibility(liste.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    private void terminer(Rappel r, boolean termine) {
        Context app = requireContext().getApplicationContext();
        ecran().ecrire(() -> {
            new RappelDao(app).terminer(r.id, termine);
            if (termine) Alarmes.annuler(app, r.id);
            else if (r.echeance > System.currentTimeMillis()) Alarmes.programmer(app, r);
        });
    }

    private void supprimer(Rappel r) {
        Context app = requireContext().getApplicationContext();
        ecran().ecrire(() -> {
            Alarmes.annuler(app, r.id);
            new RappelDao(app).supprimer(r.id);
        });
    }

    private final class Adaptateur extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private List<Rappel> rappels = Collections.emptyList();

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            return new RecyclerView.ViewHolder(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_rappel, parent, false)) { };
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int position) {
            Rappel r = rappels.get(position);
            Context context = h.itemView.getContext();
            long maintenant = System.currentTimeMillis();
            boolean retard = !r.termine && r.echeance < maintenant;

            TextView titre = h.itemView.findViewById(R.id.titre);
            titre.setText(r.titre);
            titre.setPaintFlags(r.termine ? titre.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG
                    : titre.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
            TextView date = h.itemView.findViewById(R.id.date);
            String quand = Dates.complet(r.echeance, maintenant);
            date.setText(retard ? context.getString(R.string.en_retard, quand) : quand);
            date.setTextColor(ContextCompat.getColor(context, retard ? R.color.erreur : R.color.sur_surface_douce));

            CompoundButton coche = h.itemView.findViewById(R.id.termine);
            coche.setOnCheckedChangeListener(null);
            coche.setChecked(r.termine);
            coche.setOnCheckedChangeListener((b, oui) -> terminer(r, oui));
            h.itemView.findViewById(R.id.supprimer).setOnClickListener(v -> supprimer(r));
            h.itemView.setOnClickListener(v -> {
                if (r.conversationId != -1) startActivity(ChatActivity.intent(context, r.conversationId));
            });
        }

        @Override
        public int getItemCount() {
            return rappels.size();
        }
    }
}
