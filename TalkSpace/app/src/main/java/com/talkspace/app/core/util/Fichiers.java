package com.talkspace.app.core.util;

import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.provider.OpenableColumns;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.UUID;

/**
 * Copie des photos et documents dans le stockage privé de l'application :
 * ils restent lisibles même si l'original est déplacé ou supprimé.
 */
public final class Fichiers {

    public static final long TAILLE_MAX = 25L * 1024 * 1024;
    private static final int COTE_MAX = 1600;

    private Fichiers() {
    }

    /** Réduit et redresse l'image, puis renvoie l'adresse de la copie. */
    public static String importerImage(Context context, Uri source) throws IOException {
        Bitmap image = decoder(context, source, COTE_MAX);
        if (image == null) throw new IOException("Image illisible");
        image = redresser(context, source, image);
        File cible = new File(dossier(context, "media"), "img_" + UUID.randomUUID() + ".jpg");
        try (OutputStream out = new FileOutputStream(cible)) {
            if (!image.compress(Bitmap.CompressFormat.JPEG, 85, out)) {
                throw new IOException("Écriture de l'image impossible");
            }
        }
        return Uri.fromFile(cible).toString();
    }

    public static String importerDocument(Context context, Uri source, String nom) throws IOException {
        File dossier = new File(dossier(context, "documents"), UUID.randomUUID().toString());
        if (!dossier.mkdirs()) throw new IOException("Dossier inaccessible");
        File cible = new File(dossier, nom.replaceAll("[\\\\/:*?\"<>|]", "_"));
        boolean complet = false;
        try (InputStream in = context.getContentResolver().openInputStream(source);
             OutputStream out = new FileOutputStream(cible)) {
            if (in == null) throw new IOException("Fichier illisible");
            byte[] tampon = new byte[16 * 1024];
            long total = 0;
            int lu;
            while ((lu = in.read(tampon)) != -1) {
                total += lu;
                if (total > TAILLE_MAX) throw new FichierTropGros();
                out.write(tampon, 0, lu);
            }
            complet = true;
        } finally {
            if (!complet) {
                cible.delete();
                dossier.delete();
            }
        }
        return Uri.fromFile(cible).toString();
    }

    public static class FichierTropGros extends IOException {
    }

    public static String nom(Context context, Uri uri) {
        try (Cursor c = context.getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (i != -1 && c.getString(i) != null && !c.getString(i).trim().isEmpty()) {
                    return c.getString(i).trim();
                }
            }
        } catch (RuntimeException ignored) {
            // Certains fournisseurs ne donnent pas le nom : on utilise le nom par défaut.
        }
        return "document";
    }

    /** Adresse temporaire dans laquelle l'appareil photo écrit l'image en pleine résolution. */
    public static Uri nouvellePhoto(Context context) {
        File dossier = new File(context.getCacheDir(), "camera");
        dossier.mkdirs();
        return partage(context, Uri.fromFile(new File(dossier, UUID.randomUUID() + ".jpg")).toString());
    }

    /** Convertit une adresse interne file:// en adresse content:// utilisable par une autre application. */
    public static Uri partage(Context context, String adresse) {
        Uri uri = Uri.parse(adresse);
        if (!"file".equals(uri.getScheme())) return uri;
        return FileProvider.getUriForFile(context, context.getPackageName() + ".fichiers",
                new File(uri.getPath()));
    }

    /** Efface un fichier copié par l'application ; ignore toute adresse extérieure. */
    public static void supprimer(Context context, String adresse) {
        if (adresse == null || adresse.isEmpty()) return;
        Uri uri = Uri.parse(adresse);
        if (!"file".equals(uri.getScheme()) || uri.getPath() == null) return;
        if (uri.getPath().startsWith(context.getFilesDir().getPath() + "/")) {
            new File(uri.getPath()).delete();
        }
    }

    public static Bitmap decoder(Context context, Uri uri, int coteMax) throws IOException {
        BitmapFactory.Options bornes = new BitmapFactory.Options();
        bornes.inJustDecodeBounds = true;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, bornes);
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = 1;
        while (Math.max(bornes.outWidth, bornes.outHeight) / options.inSampleSize > coteMax) {
            options.inSampleSize *= 2;
        }
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            return BitmapFactory.decodeStream(in, null, options);
        }
    }

    private static Bitmap redresser(Context context, Uri uri, Bitmap image) {
        int angle = 0;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in != null) {
                int o = new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1);
                if (o == ExifInterface.ORIENTATION_ROTATE_90) angle = 90;
                else if (o == ExifInterface.ORIENTATION_ROTATE_180) angle = 180;
                else if (o == ExifInterface.ORIENTATION_ROTATE_270) angle = 270;
            }
        } catch (IOException ignored) {
            // Pas de données EXIF (PNG, WebP...) : l'image est gardée telle quelle.
        }
        if (angle == 0) return image;
        Matrix m = new Matrix();
        m.postRotate(angle);
        return Bitmap.createBitmap(image, 0, 0, image.getWidth(), image.getHeight(), m, true);
    }

    private static File dossier(Context context, String nom) throws IOException {
        File d = new File(context.getFilesDir(), nom);
        if (!d.exists() && !d.mkdirs()) throw new IOException("Dossier inaccessible");
        return d;
    }
}
