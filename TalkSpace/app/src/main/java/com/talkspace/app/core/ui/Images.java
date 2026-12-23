package com.talkspace.app.core.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.util.LruCache;
import android.widget.ImageView;

import com.talkspace.app.R;
import com.talkspace.app.core.util.Fichiers;
import com.talkspace.app.core.util.Taches;

/** Chargement d'images en arrière-plan avec cache mémoire : le défilement reste fluide. */
public final class Images {

    private static final LruCache<String, Bitmap> CACHE =
            new LruCache<String, Bitmap>((int) (Runtime.getRuntime().maxMemory() / 1024 / 8)) {
                @Override
                protected int sizeOf(String cle, Bitmap image) {
                    return image.getByteCount() / 1024;
                }
            };

    private Images() {
    }

    /** @param absente action si l'image ne peut pas être lue */
    public static void charger(ImageView vue, String adresse, int coteMax, Runnable absente) {
        String cle = adresse + "@" + coteMax;
        vue.setTag(R.id.image_demandee, cle);
        Bitmap enCache = CACHE.get(cle);
        if (enCache != null) {
            vue.setImageBitmap(enCache);
            return;
        }
        vue.setImageDrawable(null);
        Context app = vue.getContext().getApplicationContext();
        Taches.media(() -> {
            Bitmap image = Fichiers.decoder(app, Uri.parse(adresse), coteMax);
            if (image == null) throw new java.io.IOException("Image illisible : " + adresse);
            CACHE.put(cle, image);
            return image;
        }, image -> {
            // La vue a pu être réutilisée pour une autre ligne entre-temps.
            if (cle.equals(vue.getTag(R.id.image_demandee))) vue.setImageBitmap(image);
        }, e -> {
            if (cle.equals(vue.getTag(R.id.image_demandee))) absente.run();
        });
    }

    public static void annuler(ImageView vue) {
        vue.setTag(R.id.image_demandee, null);
        vue.setImageDrawable(null);
    }
}
