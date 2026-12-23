package com.talkspace.app.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import com.talkspace.app.R;
import com.talkspace.app.accueil.MainActivity;
import com.talkspace.app.core.BaseActivity;
import com.talkspace.app.core.ui.Dialogues;
import com.talkspace.app.core.ui.Saisie;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;

public class InscriptionActivity extends BaseActivity {

    private View racine;

    @Override
    protected void onCreate(Bundle etat) {
        super.onCreate(etat);
        setContentView(R.layout.activity_inscription);
        racine = findViewById(android.R.id.content);

        MaterialAutoCompleteTextView question = findViewById(R.id.question);
        String[] questions = getResources().getStringArray(R.array.questions_secretes);
        question.setSimpleItems(questions);
        if (etat == null) question.setText(questions[0], false);

        LinearProgressIndicator force = findViewById(R.id.force);
        Saisie.ecouter(findViewById(R.id.mot_de_passe), t ->
                force.setProgressCompat(Validation.force(t), true));
        findViewById(R.id.valider).setOnClickListener(v -> inscrire(v));
    }

    private void inscrire(View bouton) {
        String prenom = Dialogues.lire(racine, R.id.prenom);
        String nom = Dialogues.lire(racine, R.id.nom);
        String email = Dialogues.lire(racine, R.id.email);
        String mdp = ((TextView) findViewById(R.id.mot_de_passe)).getText().toString();
        String confirmation = ((TextView) findViewById(R.id.confirmation)).getText().toString();
        String question = Dialogues.lire(racine, R.id.question);
        String reponse = Dialogues.lire(racine, R.id.reponse);

        boolean ok = verifier(R.id.bloc_prenom, Validation.nom(prenom), R.string.erreur_nom);
        ok &= verifier(R.id.bloc_nom, Validation.nom(nom), R.string.erreur_nom);
        ok &= verifier(R.id.bloc_email, Validation.email(email), R.string.erreur_email);
        ok &= verifier(R.id.bloc_mot_de_passe, Validation.nouveauMotDePasse(mdp), R.string.regle_mot_de_passe);
        ok &= verifier(R.id.bloc_confirmation, mdp.equals(confirmation), R.string.erreur_confirmation);
        ok &= verifier(R.id.bloc_reponse, !reponse.isEmpty(), R.string.champ_obligatoire);
        if (!ok) return;

        bouton.setEnabled(false);
        CompteDao dao = new CompteDao(this);
        charger(() -> dao.inscrire(nom, prenom, email, mdp, question, reponse), id -> {
            bouton.setEnabled(true);
            if (id == -1) {
                Dialogues.erreur(racine, R.id.bloc_email, R.string.email_deja_utilise);
                return;
            }
            session.ouvrir(id, email, true);
            startActivity(new Intent(this, MainActivity.class)
                    .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
            finish();
        });
    }

    private boolean verifier(int bloc, boolean valide, int erreur) {
        Dialogues.erreur(racine, bloc, valide ? 0 : erreur);
        return valide;
    }
}
