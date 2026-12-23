package com.talkspace.app.core;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.talkspace.app.R;
import com.talkspace.app.auth.LoginActivity;
import com.talkspace.app.core.util.Evenements;
import com.talkspace.app.core.util.Session;
import com.talkspace.app.core.util.Taches;
import com.google.android.material.appbar.MaterialToolbar;

import java.util.concurrent.Callable;
import java.util.function.Consumer;

/**
 * Comportement commun à tous les écrans : affichage bord à bord, session,
 * chargement en arrière-plan et rafraîchissement quand les données changent.
 */
public abstract class BaseActivity extends AppCompatActivity {

    protected Session session;
    private final Runnable ecouteur = this::rafraichir;

    @Override
    protected void onCreate(Bundle etat) {
        EdgeToEdge.enable(this);
        super.onCreate(etat);
        session = new Session(this);
    }

    /** Ajoute autour du contenu la place des barres système, de l'encoche et du clavier. */
    @Override
    public void setContentView(int layout) {
        super.setContentView(layout);
        View racine = ((ViewGroup) findViewById(android.R.id.content)).getChildAt(0);
        ViewCompat.setOnApplyWindowInsetsListener(racine, (v, insets) -> {
            Insets b = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            v.setPadding(b.left, b.top, b.right, b.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
        MaterialToolbar barre = findViewById(R.id.barre);
        if (barre != null && barre.getNavigationIcon() != null) {
            barre.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        Evenements.ecouter(ecouteur);
        rafraichir();
    }

    @Override
    protected void onPause() {
        Evenements.arreter(ecouteur);
        super.onPause();
    }

    /** Recharge les données affichées. Appelée au retour sur l'écran et à chaque modification. */
    protected void rafraichir() {
    }

    public Session session() {
        return session;
    }

    public long moi() {
        return session.utilisateurId();
    }

    /** Renvoie vers la connexion et ferme l'écran si personne n'est connecté. */
    protected boolean sessionAbsente() {
        if (session.connectee()) return false;
        ouvrirConnexion();
        return true;
    }

    public void ouvrirConnexion() {
        startActivity(new Intent(this, LoginActivity.class)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        finish();
    }

    /** Exécute un travail sur la base puis affiche le résultat, si l'écran existe encore. */
    public <T> void charger(Callable<T> travail, Consumer<T> succes) {
        Taches.base(travail, r -> {
            if (!isDestroyed()) succes.accept(r);
        }, e -> message(R.string.erreur_generale));
    }

    /** Écriture en base, suivie du rafraîchissement des écrans visibles. */
    public void ecrire(Runnable travail) {
        charger(() -> {
            travail.run();
            return true;
        }, r -> Evenements.donneesModifiees());
    }

    public void message(@StringRes int texte) {
        Toast.makeText(this, texte, Toast.LENGTH_SHORT).show();
    }
}
