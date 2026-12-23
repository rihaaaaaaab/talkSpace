package com.talkspace.app.groupes;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.talkspace.app.R;
import com.talkspace.app.accueil.ContactAdapter;
import com.talkspace.app.chat.ChatActivity;
import com.talkspace.app.core.BaseActivity;
import com.talkspace.app.core.db.UtilisateurDao;
import com.talkspace.app.core.ui.Dialogues;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class NouveauGroupeActivity extends BaseActivity {

    private final Set<Long> selection = new LinkedHashSet<>();
    private View racine;

    @Override
    protected void onCreate(Bundle etat) {
        super.onCreate(etat);
        if (sessionAbsente()) return;
        setContentView(R.layout.activity_nouveau_groupe);
        racine = findViewById(android.R.id.content);
        if (etat != null) {
            for (long id : etat.getLongArray("selection")) selection.add(id);
        }
        ContactAdapter adapter = new ContactAdapter(selection, u -> afficherNombre());
        ((RecyclerView) findViewById(R.id.liste)).setAdapter(adapter);
        afficherNombre();
        findViewById(R.id.valider).setOnClickListener(v -> creer(v));

        UtilisateurDao dao = new UtilisateurDao(this);
        long moi = moi();
        charger(() -> dao.rechercher("", moi), adapter::afficher);
    }

    @Override
    protected void onSaveInstanceState(Bundle etat) {
        super.onSaveInstanceState(etat);
        etat.putLongArray("selection", selection.stream().mapToLong(Long::longValue).toArray());
    }

    private void afficherNombre() {
        int n = selection.size();
        ((TextView) findViewById(R.id.selection)).setText(n == 0 ? getString(R.string.choisir_membres)
                : getResources().getQuantityString(R.plurals.selection, n, n));
    }

    private void creer(View bouton) {
        String titre = Dialogues.lire(racine, R.id.titre);
        Dialogues.erreur(racine, R.id.bloc_titre, titre.length() < 2 ? R.string.erreur_nom : 0);
        if (titre.length() < 2) return;
        if (selection.isEmpty()) {
            message(R.string.choisir_membres);
            return;
        }
        bouton.setEnabled(false);
        String description = Dialogues.lire(racine, R.id.description);
        List<Long> membres = new ArrayList<>(selection);
        GroupeDao dao = new GroupeDao(this);
        long moi = moi();
        charger(() -> dao.creer(titre, description, moi, membres), id -> {
            startActivity(ChatActivity.intent(this, id));
            finish();
        });
    }
}
