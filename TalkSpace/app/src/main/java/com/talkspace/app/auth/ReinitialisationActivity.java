package com.talkspace.app.auth;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import com.talkspace.app.R;
import com.talkspace.app.core.BaseActivity;
import com.talkspace.app.core.ui.Dialogues;

import java.util.Optional;

/** Mot de passe oublié : il faut répondre à la question secrète pour en choisir un nouveau. */
public class ReinitialisationActivity extends BaseActivity {

    public static final String EMAIL = "email";
    private static final String QUESTION = "question";

    private View racine;
    private String email = "";

    @Override
    protected void onCreate(Bundle etat) {
        super.onCreate(etat);
        setContentView(R.layout.activity_reinitialisation);
        racine = findViewById(android.R.id.content);
        TextView champ = findViewById(R.id.email);
        champ.setText(getIntent().getStringExtra(EMAIL));
        findViewById(R.id.continuer).setOnClickListener(v -> chercherQuestion());
        findViewById(R.id.valider).setOnClickListener(v -> reinitialiser(v));
        if (etat != null && etat.containsKey(QUESTION)) {
            email = etat.getString(EMAIL);
            afficherQuestion(etat.getString(QUESTION));
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle etat) {
        super.onSaveInstanceState(etat);
        if (!email.isEmpty()) {
            etat.putString(EMAIL, email);
            etat.putString(QUESTION, Dialogues.lire(racine, R.id.question));
        }
    }

    private void chercherQuestion() {
        String saisi = Dialogues.lire(racine, R.id.email);
        if (!Validation.email(saisi)) {
            Dialogues.erreur(racine, R.id.bloc_email, R.string.erreur_email);
            return;
        }
        CompteDao dao = new CompteDao(this);
        charger(() -> Optional.ofNullable(dao.question(saisi)), question -> {
            Dialogues.erreur(racine, R.id.bloc_email, question.isPresent() ? 0 : R.string.question_absente);
            if (question.isPresent()) {
                email = saisi;
                afficherQuestion(question.get());
            }
        });
    }

    private void afficherQuestion(String question) {
        findViewById(R.id.bloc_email).setEnabled(false);
        findViewById(R.id.continuer).setVisibility(View.GONE);
        findViewById(R.id.etape_reponse).setVisibility(View.VISIBLE);
        ((TextView) findViewById(R.id.question)).setText(question);
    }

    private void reinitialiser(View bouton) {
        String reponse = Dialogues.lire(racine, R.id.reponse);
        String mdp = ((TextView) findViewById(R.id.mot_de_passe)).getText().toString();
        String confirmation = ((TextView) findViewById(R.id.confirmation)).getText().toString();
        boolean valide = Validation.nouveauMotDePasse(mdp);
        Dialogues.erreur(racine, R.id.bloc_mot_de_passe, valide ? 0 : R.string.regle_mot_de_passe);
        Dialogues.erreur(racine, R.id.bloc_confirmation, mdp.equals(confirmation) ? 0 : R.string.erreur_confirmation);
        if (!valide || !mdp.equals(confirmation)) return;
        if (session.secondesDeBlocage() > 0) {
            message(R.string.patienter);
            return;
        }
        bouton.setEnabled(false);
        CompteDao dao = new CompteDao(this);
        charger(() -> dao.reinitialiser(email, reponse, mdp), reussi -> {
            bouton.setEnabled(true);
            if (reussi) {
                session.effacerEchecs();
                message(R.string.mot_de_passe_change);
                finish();
            } else {
                session.noterEchec();
                Dialogues.erreur(racine, R.id.bloc_reponse, R.string.reponse_incorrecte);
            }
        });
    }
}
