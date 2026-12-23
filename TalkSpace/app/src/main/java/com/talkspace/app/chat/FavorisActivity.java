package com.talkspace.app.chat;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.talkspace.app.R;
import com.talkspace.app.core.BaseActivity;
import com.talkspace.app.core.modele.Message;
import com.talkspace.app.core.ui.AvatarView;
import com.talkspace.app.core.util.Dates;

import java.util.Collections;
import java.util.List;

/** Messages marqués d'une étoile, toutes discussions confondues. */
public class FavorisActivity extends BaseActivity {

    private RecyclerView liste;

    @Override
    protected void onCreate(Bundle etat) {
        super.onCreate(etat);
        if (sessionAbsente()) return;
        setContentView(R.layout.activity_favoris);
        liste = findViewById(R.id.liste);
    }

    @Override
    protected void rafraichir() {
        if (liste == null) return;
        MessageDao dao = new MessageDao(this);
        long moi = moi();
        charger(() -> dao.favoris(moi), messages -> {
            liste.setAdapter(new Adaptateur(messages));
            findViewById(R.id.vide).setVisibility(messages.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    private final class Adaptateur extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private final List<Message> messages;

        Adaptateur(List<Message> messages) {
            this.messages = Collections.unmodifiableList(messages);
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_contact, parent, false);
            ((TextView) v.findViewById(R.id.detail)).setMaxLines(3);
            return new RecyclerView.ViewHolder(v) { };
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int position) {
            Message m = messages.get(position);
            ((AvatarView) h.itemView.findViewById(R.id.avatar)).afficher(m.expediteurNom, "");
            ((TextView) h.itemView.findViewById(R.id.nom)).setText(m.expediteurNom);
            ((TextView) h.itemView.findViewById(R.id.detail))
                    .setText(Message.apercu(m.type, m.contenu, m.supprime));
            TextView date = h.itemView.findViewById(R.id.etiquette);
            date.setVisibility(View.VISIBLE);
            date.setText(Dates.liste(m.horodatage, System.currentTimeMillis()));
            h.itemView.setOnClickListener(v ->
                    startActivity(ChatActivity.intent(FavorisActivity.this, m.conversationId)));
        }

        @Override
        public int getItemCount() {
            return messages.size();
        }
    }
}
