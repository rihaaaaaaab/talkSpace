package com.talkspace.app.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.CompoundButton;
import android.widget.TextView;

import com.talkspace.app.R;
import com.talkspace.app.accueil.MainActivity;
import com.talkspace.app.core.BaseActivity;
import com.talkspace.app.core.db.DonneesDemo;
import com.talkspace.app.core.ui.Dialogues;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Écran de lancement : connexion, ou passage direct à l'accueil si la session est mémorisée. */
public class LoginActivity extends BaseActivity {

    private TextView email;
    private TextView motDePasse;
    private View racine;
    private View bouton;

    @Override
    protected void onCreate(Bundle etat) {
        super.onCreate(etat);
        if (session.connectee() && session.seSouvenir()) {
            ouvrirAccueil();
            return;
        }
        setContentView(R.layout.activity_login);
        racine = findViewById(android.R.id.content);
        email = findViewById(R.id.email);
        motDePasse = findViewById(R.id.mot_de_passe);
        bouton = findViewById(R.id.connexion);
        if (etat == null) email.setText(session.dernierEmail());

        bouton.setOnClickListener(v -> connecter());
        motDePasse.setOnEditorActionListener((v, action, e) -> {
            if (action != EditorInfo.IME_ACTION_DONE) return false;
            connecter();
            return true;
        });
        findViewById(R.id.inscription).setOnClickListener(v ->
                startActivity(new Intent(this, InscriptionActivity.class)));
        findViewById(R.id.oubli).setOnClickListener(v ->
                startActivity(new Intent(this, ReinitialisationActivity.class)
                        .putExtra(ReinitialisationActivity.EMAIL, email.getText().toString())));
        findViewById(R.id.demo).setOnClickListener(v -> choisirCompteDemo());
    }

    private void connecter() {
        if (!bouton.isEnabled()) return;
        String mail = email.getText().toString();
        String mdp = motDePasse.getText().toString();
        Dialogues.erreur(racine, R.id.bloc_email, Validation.email(mail) ? 0 : R.string.erreur_email);
        Dialogues.erreur(racine, R.id.bloc_mot_de_passe, mdp.isEmpty() ? R.string.champ_obligatoire : 0);
        if (!Validation.email(mail) || mdp.isEmpty()) return;

        long attente = session.secondesDeBlocage();
        if (attente > 0) {
            Dialogues.erreur(racine, R.id.bloc_mot_de_passe, 0);
            ((com.google.android.material.textfield.TextInputLayout) findViewById(R.id.bloc_mot_de_passe))
                    .setError(getString(R.string.trop_d_essais, attente));
            return;
        }
        bouton.setEnabled(false);
        CompteDao dao = new CompteDao(this);
        charger(() -> java.util.Optional.ofNullable(dao.authentifier(mail, mdp)), resultat -> {
            bouton.setEnabled(true);
            if (resultat.isPresent()) {
                session.effacerEchecs();
                session.ouvrir(resultat.get().id, resultat.get().email,
                        ((CompoundButton) findViewById(R.id.se_souvenir)).isChecked());
                ouvrirAccueil();
            } else {
                session.noterEchec();
                Dialogues.erreur(racine, R.id.bloc_mot_de_passe, R.string.identifiants_incorrects);
            }
        });
    }

    private void choisirCompteDemo() {
        String[] noms = new String[DonneesDemo.COMPTES.length];
        for (int i = 0; i < noms.length; i++) {
            noms[i] = DonneesDemo.COMPTES[i][0] + " " + DonneesDemo.COMPTES[i][1];
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.compte_demo)
                .setItems(noms, (d, i) -> {
                    email.setText(DonneesDemo.COMPTES[i][2]);
                    motDePasse.setText(DonneesDemo.MOT_DE_PASSE);
                })
                .show();
    }

    private void ouvrirAccueil() {
        startActivity(new Intent(this, MainActivity.class)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        finish();
    }
}
