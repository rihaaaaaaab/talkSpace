package com.talkspace.app.accueil;

import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.talkspace.app.R;
import com.talkspace.app.core.modele.Conversation;
import com.talkspace.app.core.ui.AvatarView;
import com.talkspace.app.core.util.Dates;
import com.google.android.material.color.MaterialColors;

import java.util.function.Consumer;

/** Liste des discussions. DiffUtil ne redessine que les lignes modifiées. */
class DiscussionAdapter extends ListAdapter<Conversation, DiscussionAdapter.Ligne> {

    private static final DiffUtil.ItemCallback<Conversation> COMPARAISON = new DiffUtil.ItemCallback<Conversation>() {
        @Override
        public boolean areItemsTheSame(@NonNull Conversation a, @NonNull Conversation b) {
            return a.id == b.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull Conversation a, @NonNull Conversation b) {
            return a.titre.equals(b.titre) && a.apercu.equals(b.apercu) && a.photoUri.equals(b.photoUri)
                    && a.brouillon.equals(b.brouillon) && a.dernierHorodatage == b.dernierHorodatage
                    && a.nonLus == b.nonLus && a.epinglee == b.epinglee && a.muette == b.muette
                    && a.archivee == b.archivee;
        }
    };

    private final Consumer<Conversation> ouvrir;
    private final Consumer<Conversation> menu;

    DiscussionAdapter(Consumer<Conversation> ouvrir, Consumer<Conversation> menu) {
        super(COMPARAISON);
        this.ouvrir = ouvrir;
        this.menu = menu;
    }

    @NonNull
    @Override
    public Ligne onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return new Ligne(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_discussion, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Ligne l, int position) {
        Conversation c = getItem(position);
        l.avatar.afficher(c.titre, c.photoUri);
        l.titre.setText(c.titre);
        l.date.setText(Dates.liste(c.dernierHorodatage, System.currentTimeMillis()));
        l.apercu.setText(c.brouillon.isEmpty() ? c.apercu
                : l.itemView.getContext().getString(R.string.brouillon, c.brouillon));

        boolean nonLue = c.nonLus > 0;
        l.apercu.setTypeface(null, nonLue ? Typeface.BOLD : Typeface.NORMAL);
        l.apercu.setTextColor(MaterialColors.getColor(l.apercu, nonLue
                ? com.google.android.material.R.attr.colorOnSurface
                : com.google.android.material.R.attr.colorOnSurfaceVariant));
        l.nonLus.setVisibility(nonLue ? View.VISIBLE : View.GONE);
        l.nonLus.setText(c.nonLus > 99 ? "99+" : String.valueOf(c.nonLus));
        l.epinglee.setVisibility(c.epinglee ? View.VISIBLE : View.GONE);
        l.muette.setVisibility(c.muette ? View.VISIBLE : View.GONE);

        l.itemView.setOnClickListener(v -> ouvrir.accept(c));
        l.itemView.setOnLongClickListener(v -> {
            menu.accept(c);
            return true;
        });
    }

    static class Ligne extends RecyclerView.ViewHolder {
        final AvatarView avatar;
        final TextView titre;
        final TextView date;
        final TextView apercu;
        final TextView nonLus;
        final View epinglee;
        final View muette;

        Ligne(View v) {
            super(v);
            avatar = v.findViewById(R.id.avatar);
            titre = v.findViewById(R.id.titre);
            date = v.findViewById(R.id.date);
            apercu = v.findViewById(R.id.apercu);
            nonLus = v.findViewById(R.id.non_lus);
            epinglee = v.findViewById(R.id.epinglee);
            muette = v.findViewById(R.id.muette);
        }
    }
}
