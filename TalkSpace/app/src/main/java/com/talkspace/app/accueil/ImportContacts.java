package com.talkspace.app.accueil;

import com.talkspace.app.core.db.UtilisateurDao;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Appel d'une API REST (JSON) pour ajouter des contacts fictifs de démonstration.
 * jsonplaceholder.typicode.com est un service public de test : aucune donnée réelle n'y est envoyée.
 */
final class ImportContacts {

    private static final String ADRESSE = "https://jsonplaceholder.typicode.com/users";

    private ImportContacts() {
    }

    /** À exécuter hors du thread principal. @return le nombre de contacts ajoutés */
    static int executer(UtilisateurDao dao) throws IOException, JSONException {
        HttpURLConnection connexion = (HttpURLConnection) new URL(ADRESSE).openConnection();
        connexion.setConnectTimeout(6000);
        connexion.setReadTimeout(6000);
        connexion.setRequestProperty("Accept", "application/json");
        try {
            if (connexion.getResponseCode() != HttpURLConnection.HTTP_OK) {
                throw new IOException("Code HTTP " + connexion.getResponseCode());
            }
            JSONArray contacts = new JSONArray(lire(connexion.getInputStream()));
            int ajoutes = 0;
            for (int i = 0; i < Math.min(4, contacts.length()); i++) {
                JSONObject c = contacts.getJSONObject(i);
                String[] nom = c.getString("name").trim().split("\\s+", 2);
                if (dao.ajouterContactDemo(nom[0], nom.length > 1 ? nom[1] : "", c.getString("email"),
                        "Contact fictif de démonstration")) ajoutes++;
            }
            return ajoutes;
        } finally {
            connexion.disconnect();
        }
    }

    private static String lire(InputStream flux) throws IOException {
        try (InputStream in = flux; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] tampon = new byte[4096];
            int n;
            while ((n = in.read(tampon)) != -1) out.write(tampon, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }
}
