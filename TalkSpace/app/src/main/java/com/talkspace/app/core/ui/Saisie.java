package com.talkspace.app.core.ui;

import android.text.Editable;
import android.text.TextWatcher;
import android.widget.TextView;

import java.util.function.Consumer;

/** Version courte de TextWatcher. */
public final class Saisie {

    private Saisie() {
    }

    public static void ecouter(TextView champ, Consumer<String> action) {
        champ.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int debut, int nombre, int apres) {
            }

            @Override
            public void onTextChanged(CharSequence s, int debut, int avant, int nombre) {
                action.accept(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }
}
