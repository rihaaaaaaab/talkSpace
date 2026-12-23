package com.talkspace.app.chat;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;

import com.talkspace.app.R;
import com.talkspace.app.core.BaseActivity;
import com.talkspace.app.core.ui.Images;

/** Photo en plein écran. */
public class ImageActivity extends BaseActivity {

    static final String ADRESSE = "adresse";

    @Override
    protected void onCreate(Bundle etat) {
        super.onCreate(etat);
        if (sessionAbsente()) return;
        setContentView(R.layout.activity_image);
        String adresse = getIntent().getStringExtra(ADRESSE);
        ImageView image = findViewById(R.id.image);
        Images.charger(image, adresse, 2048, () -> {
            message(R.string.photo_indisponible);
            finish();
        });
        findViewById(R.id.fermer).setOnClickListener(v -> finish());
        findViewById(R.id.partager).setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_SEND);
            PiecesJointes.joindre(this, intent, adresse);
            startActivity(Intent.createChooser(intent, getString(R.string.partager)));
        });
    }
}
