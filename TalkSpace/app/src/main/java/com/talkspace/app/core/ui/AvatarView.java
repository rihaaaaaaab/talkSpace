package com.talkspace.app.core.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.talkspace.app.core.util.Textes;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.shape.ShapeAppearanceModel;

/** Photo de profil ronde, ou initiales sur une couleur stable propre à chaque nom. */
public class AvatarView extends ShapeableImageView {

    // Toutes assez foncées pour un texte blanc lisible.
    private static final int[] COULEURS = {
            0xFF2446C8, 0xFF0B7A5E, 0xFF8A3FA8, 0xFFB3355E, 0xFF9A4A00, 0xFF0F6C86
    };

    public AvatarView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setScaleType(ScaleType.CENTER_CROP);
        setShapeAppearanceModel(ShapeAppearanceModel.builder()
                .setAllCornerSizes(ShapeAppearanceModel.PILL).build());
    }

    public void afficher(String nom, String photoUri) {
        if (photoUri == null || photoUri.isEmpty()) {
            afficherInitiales(nom);
        } else {
            Images.charger(this, photoUri, 320, () -> afficherInitiales(nom));
        }
    }

    private void afficherInitiales(String nom) {
        Images.annuler(this);
        setImageDrawable(new Initiales(Textes.initiales(nom),
                COULEURS[Math.floorMod(Textes.normaliser(nom).hashCode(), COULEURS.length)]));
    }

    private static final class Initiales extends Drawable {
        private final Paint fond = new Paint();
        private final Paint texte = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String initiales;

        Initiales(String initiales, int couleur) {
            this.initiales = initiales;
            fond.setColor(couleur);
            texte.setColor(Color.WHITE);
            texte.setTextAlign(Paint.Align.CENTER);
            texte.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Rect r = getBounds();
            canvas.drawRect(r, fond);
            texte.setTextSize(r.height() * 0.38f);
            canvas.drawText(initiales, r.exactCenterX(),
                    r.exactCenterY() - (texte.ascent() + texte.descent()) / 2, texte);
        }

        @Override
        public void setAlpha(int alpha) {
            fond.setAlpha(alpha);
            texte.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter filtre) {
            fond.setColorFilter(filtre);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
