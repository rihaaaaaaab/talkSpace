package com.talkspace.app.core.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;

import com.talkspace.app.R;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.function.Consumer;

/** Menu qui s'ouvre depuis le bas de l'écran. Exemple : new Feuille(ctx, titre).option(...).afficher(). */
public final class Feuille {

    private final Context context;
    private final BottomSheetDialog dialogue;
    private final View vue;

    public Feuille(Context context, String titre) {
        this.context = context;
        dialogue = new BottomSheetDialog(context);
        dialogue.setContentView(R.layout.feuille);
        vue = dialogue.findViewById(R.id.options);
        ((TextView) dialogue.findViewById(R.id.titre)).setText(titre);
    }

    public Feuille option(@DrawableRes int icone, @StringRes int libelle, Runnable action) {
        ViewGroup options = (ViewGroup) vue;
        TextView ligne = (TextView) LayoutInflater.from(context).inflate(R.layout.item_option, options, false);
        ligne.setText(libelle);
        ligne.setCompoundDrawablesRelativeWithIntrinsicBounds(icone, 0, 0, 0);
        ligne.setOnClickListener(v -> {
            dialogue.dismiss();
            action.run();
        });
        options.addView(ligne);
        return this;
    }

    public Feuille reactions(String[] emojis, String actuelle, Consumer<String> choix) {
        ViewGroup bande = dialogue.findViewById(R.id.reactions);
        bande.setVisibility(View.VISIBLE);
        int taille = (int) (48 * context.getResources().getDisplayMetrics().density);
        for (String emoji : emojis) {
            TextView t = new TextView(context);
            t.setText(emoji);
            t.setTextSize(24);
            t.setTextColor(0xFF000000);
            t.setGravity(android.view.Gravity.CENTER);
            if (emoji.equals(actuelle)) t.setBackgroundResource(R.drawable.fond_etiquette);
            t.setOnClickListener(v -> {
                dialogue.dismiss();
                choix.accept(emoji);
            });
            bande.addView(t, taille, taille);
        }
        return this;
    }

    public void afficher() {
        dialogue.show();
    }
}
