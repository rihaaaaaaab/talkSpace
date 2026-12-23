package com.talkspace.app.chat;

import android.graphics.Typeface;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.talkspace.app.R;
import com.talkspace.app.core.modele.Message;
import com.talkspace.app.core.modele.OptionSondage;
import com.talkspace.app.core.ui.Images;
import com.talkspace.app.core.util.Dates;

import java.util.Map;

/** Bulles de messages, séparateurs de date et annonces du groupe. */
class MessageAdapter extends ListAdapter<MessageAdapter.Ligne, RecyclerView.ViewHolder> {

    interface Actions {
        void menuMessage(Message m);
        void ouvrirImage(Message m);
        void ouvrirFichier(Message m);
        void voter(Message m, long option);
        void allerA(long message);
    }

    /** Soit un message, soit un séparateur (date). */
    static final class Ligne {
        final Message message;
        final String separateur;
        final String empreinte;

        Ligne(Message message) {
            this.message = message;
            this.separateur = null;
            this.empreinte = message.empreinte();
        }

        Ligne(String separateur) {
            this.message = null;
            this.separateur = separateur;
            this.empreinte = separateur;
        }
    }

    private static final DiffUtil.ItemCallback<Ligne> COMPARAISON = new DiffUtil.ItemCallback<Ligne>() {
        @Override
        public boolean areItemsTheSame(@NonNull Ligne a, @NonNull Ligne b) {
            if (a.message == null || b.message == null) {
                return a.message == b.message && a.separateur.equals(b.separateur);
            }
            return a.message.id == b.message.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull Ligne a, @NonNull Ligne b) {
            return a.empreinte.equals(b.empreinte);
        }
    };

    private static final int CENTRE = 0;
    private static final int BULLE = 1;

    private final long moi;
    private final Actions actions;
    private boolean groupe;

    MessageAdapter(long moi, Actions actions) {
        super(COMPARAISON);
        this.moi = moi;
        this.actions = actions;
    }

    void definirGroupe(boolean groupe) {
        this.groupe = groupe;
    }

    @Override
    public int getItemViewType(int position) {
        Message m = getItem(position).message;
        return m == null || Message.SYSTEME.equals(m.type) ? CENTRE : BULLE;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        return type == CENTRE
                ? new Centre(inflater.inflate(R.layout.item_separateur, parent, false))
                : new Bulle(inflater.inflate(R.layout.item_message, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Ligne ligne = getItem(position);
        if (holder instanceof Centre) {
            ((Centre) holder).texte.setText(ligne.message == null ? ligne.separateur : ligne.message.contenu);
        } else {
            ((Bulle) holder).afficher(ligne.message);
        }
    }

    private static final class Centre extends RecyclerView.ViewHolder {
        final TextView texte;

        Centre(View v) {
            super(v);
            texte = v.findViewById(R.id.texte);
        }
    }

    private final class Bulle extends RecyclerView.ViewHolder {
        final LinearLayout racine;
        final View bulle;
        final TextView auteur;
        final View citation;
        final TextView citationAuteur;
        final TextView citationTexte;
        final ImageView image;
        final TextView contenu;
        final LinearLayout sondage;
        final ImageView favori;
        final TextView heure;
        final ImageView accuse;
        final TextView reactions;

        Bulle(View v) {
            super(v);
            racine = v.findViewById(R.id.racine);
            bulle = v.findViewById(R.id.bulle);
            auteur = v.findViewById(R.id.auteur);
            citation = v.findViewById(R.id.citation);
            citationAuteur = v.findViewById(R.id.citation_auteur);
            citationTexte = v.findViewById(R.id.citation_texte);
            image = v.findViewById(R.id.image);
            contenu = v.findViewById(R.id.contenu);
            sondage = v.findViewById(R.id.sondage);
            favori = v.findViewById(R.id.favori);
            heure = v.findViewById(R.id.heure);
            accuse = v.findViewById(R.id.accuse);
            reactions = v.findViewById(R.id.reactions);
        }

        void afficher(Message m) {
            boolean envoye = m.expediteurId == moi;
            int principal = envoye ? couleur(R.color.sur_bulle_envoyee) : couleur(R.color.sur_surface);
            int discret = envoye ? couleur(R.color.sur_bulle_envoyee_douce) : couleur(R.color.sur_surface_douce);

            racine.setGravity(envoye ? Gravity.END : Gravity.START);
            bulle.setBackgroundResource(envoye ? R.drawable.fond_bulle_envoyee : R.drawable.fond_bulle_recue);
            auteur.setVisibility(groupe && !envoye ? View.VISIBLE : View.GONE);
            auteur.setText(m.expediteurNom);

            citation.setVisibility(m.reponseId > 0 && !m.supprime ? View.VISIBLE : View.GONE);
            citationAuteur.setText(m.reponseAuteur);
            citationTexte.setText(m.reponseExtrait);
            citation.setOnClickListener(v -> actions.allerA(m.reponseId));

            afficherContenu(m, principal, discret);
            afficherSondage(m);

            String h = Dates.heure(m.horodatage);
            heure.setText(m.modifie && !m.supprime
                    ? itemView.getContext().getString(R.string.modifie_a, h) : h);
            heure.setTextColor(discret);
            favori.setVisibility(m.favori ? View.VISIBLE : View.GONE);
            favori.setColorFilter(discret);
            accuse.setVisibility(envoye && !m.supprime ? View.VISIBLE : View.GONE);
            accuse.setImageResource(m.lu ? R.drawable.ic_lu : R.drawable.ic_check);
            accuse.setColorFilter(m.lu ? couleur(R.color.accuse_lu) : discret);
            accuse.setContentDescription(itemView.getContext().getString(m.lu ? R.string.lu : R.string.envoye));

            StringBuilder r = new StringBuilder();
            for (Map.Entry<String, Integer> e : m.reactions.entrySet()) {
                if (r.length() > 0) r.append("  ");
                r.append(e.getKey());
                if (e.getValue() > 1) r.append(' ').append(e.getValue());
            }
            reactions.setText(r);
            reactions.setVisibility(r.length() == 0 ? View.GONE : View.VISIBLE);
            reactions.setOnClickListener(v -> actions.menuMessage(m));

            bulle.setOnClickListener(v -> {
                if (m.supprime) return;
                if (Message.FICHIER.equals(m.type)) actions.ouvrirFichier(m);
            });
            View.OnLongClickListener menu = v -> {
                if (!m.supprime) actions.menuMessage(m);
                return true;
            };
            bulle.setOnLongClickListener(menu);
            image.setOnLongClickListener(menu);
            citation.setOnLongClickListener(menu);
        }

        private void afficherContenu(Message m, int principal, int discret) {
            boolean photo = Message.IMAGE.equals(m.type) && !m.supprime && !m.mediaUri.isEmpty();
            contenu.setText(m.supprime ? itemView.getContext().getString(R.string.message_supprime) : m.contenu);
            contenu.setTextColor(m.supprime ? discret : principal);
            contenu.setTypeface(null, m.supprime ? Typeface.ITALIC
                    : Message.SONDAGE.equals(m.type) ? Typeface.BOLD : Typeface.NORMAL);
            contenu.setVisibility(contenu.length() == 0 ? View.GONE : View.VISIBLE);
            contenu.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    Message.FICHIER.equals(m.type) && !m.supprime ? R.drawable.ic_fichier : 0, 0, 0, 0);
            androidx.core.widget.TextViewCompat.setCompoundDrawableTintList(contenu,
                    android.content.res.ColorStateList.valueOf(principal));

            image.setVisibility(photo ? View.VISIBLE : View.GONE);
            if (photo) {
                Images.charger(image, m.mediaUri, 720, () -> {
                    image.setVisibility(View.GONE);
                    contenu.setVisibility(View.VISIBLE);
                    contenu.setText(R.string.photo_indisponible);
                });
                image.setOnClickListener(v -> actions.ouvrirImage(m));
            } else {
                Images.annuler(image);
            }
        }

        private void afficherSondage(Message m) {
            sondage.removeAllViews();
            sondage.setVisibility(m.options.isEmpty() || m.supprime ? View.GONE : View.VISIBLE);
            if (m.supprime) return;
            int total = 0;
            for (OptionSondage o : m.options) total += o.votes;
            LayoutInflater inflater = LayoutInflater.from(sondage.getContext());
            for (OptionSondage o : m.options) {
                View v = inflater.inflate(R.layout.item_vote, sondage, false);
                ((ProgressBar) v.findViewById(R.id.barre_votes))
                        .setProgress(total == 0 ? 0 : 100 * o.votes / total);
                TextView libelle = v.findViewById(R.id.libelle);
                libelle.setText(itemView.getContext().getString(R.string.vote_ligne, o.libelle, o.votes));
                libelle.setSelected(o.monVote);
                libelle.setCompoundDrawablesRelativeWithIntrinsicBounds(
                        o.monVote ? R.drawable.ic_check : 0, 0, 0, 0);
                libelle.setOnClickListener(x -> actions.voter(m, o.id));
                sondage.addView(v);
            }
        }

        private int couleur(int id) {
            return ContextCompat.getColor(itemView.getContext(), id);
        }
    }
}
