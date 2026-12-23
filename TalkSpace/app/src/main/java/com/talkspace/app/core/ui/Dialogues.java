package com.talkspace.app.core.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

import androidx.annotation.LayoutRes;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;

import com.talkspace.app.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import java.util.function.Consumer;
import java.util.function.Predicate;

/** Boîtes de dialogue communes. */
public final class Dialogues {

    private Dialogues() {
    }

    public static void confirmer(Context context, String titre, String message,
                                 @StringRes int action, Runnable suite) {
        new MaterialAlertDialogBuilder(context)
                .setTitle(titre)
                .setMessage(message)
                .setPositiveButton(action, (d, w) -> suite.run())
                .setNegativeButton(R.string.annuler, null)
                .show();
    }

    /** Demande un texte non vide. */
    public static void texte(Context context, @StringRes int titre, @StringRes int indication,
                             String valeur, Consumer<String> suite) {
        AlertDialog[] dialogue = new AlertDialog[1];
        dialogue[0] = formulaire(context, titre, R.layout.dialogue_champ, R.string.enregistrer, vue -> {
            String saisie = lire(vue, R.id.valeur);
            if (saisie.isEmpty()) {
                erreur(vue, R.id.bloc_valeur, R.string.champ_obligatoire);
                return false;
            }
            suite.accept(saisie);
            return true;
        });
        TextView champ = dialogue[0].findViewById(R.id.valeur);
        ((TextInputLayout) dialogue[0].findViewById(R.id.bloc_valeur)).setHint(context.getString(indication));
        champ.setText(valeur);
    }

    /**
     * Formulaire dont le bouton ne ferme la fenêtre que si la saisie est valide.
     *
     * @param valider reçoit la vue et renvoie true pour fermer
     */
    public static AlertDialog formulaire(Context context, @StringRes int titre, @LayoutRes int layout,
                                         @StringRes int action, Predicate<View> valider) {
        View vue = LayoutInflater.from(context).inflate(layout, null);
        AlertDialog dialogue = new MaterialAlertDialogBuilder(context)
                .setTitle(titre)
                .setView(vue)
                .setPositiveButton(action, null)
                .setNegativeButton(R.string.annuler, null)
                .create();
        if (dialogue.getWindow() != null) {
            dialogue.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        dialogue.show();
        dialogue.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (valider.test(vue)) dialogue.dismiss();
        });
        return dialogue;
    }

    public static String lire(View racine, int champ) {
        return ((TextView) racine.findViewById(champ)).getText().toString().trim();
    }

    /** Affiche (ou efface, avec 0) l'erreur d'un TextInputLayout. */
    public static void erreur(View racine, int bloc, @StringRes int message) {
        TextInputLayout champ = racine.findViewById(bloc);
        champ.setError(message == 0 ? null : racine.getContext().getString(message));
        if (message != 0) champ.requestFocus();
    }
}
