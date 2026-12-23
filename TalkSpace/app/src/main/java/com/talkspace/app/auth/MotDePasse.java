package com.talkspace.app.auth;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Hachage des mots de passe : PBKDF2 avec un sel aléatoire par compte.
 * La version 1.0 utilisait SHA-256 sans sel ; ces anciens hachages restent vérifiables,
 * puis CompteDao les remplace à la première connexion réussie.
 */
public final class MotDePasse {

    private static final int ITERATIONS = 120_000;
    private static final int BITS = 256;

    private MotDePasse() {
    }

    public static String hacher(String motDePasse) {
        byte[] sel = new byte[16];
        new SecureRandom().nextBytes(sel);
        Base64.Encoder b64 = Base64.getEncoder();
        return "pbkdf2$" + ITERATIONS + "$" + b64.encodeToString(sel) + "$"
                + b64.encodeToString(deriver(motDePasse, sel, ITERATIONS));
    }

    public static boolean verifier(String motDePasse, String stocke) {
        if (motDePasse == null || stocke == null) return false;
        if (estAncienFormat(stocke)) {
            return MessageDigest.isEqual(sha256(motDePasse).getBytes(StandardCharsets.UTF_8),
                    stocke.getBytes(StandardCharsets.UTF_8));
        }
        String[] p = stocke.split("\\$");
        if (p.length != 4 || !"pbkdf2".equals(p[0])) return false;
        byte[] sel = Base64.getDecoder().decode(p[2]);
        byte[] attendu = Base64.getDecoder().decode(p[3]);
        return MessageDigest.isEqual(attendu, deriver(motDePasse, sel, Integer.parseInt(p[1])));
    }

    public static boolean estAncienFormat(String stocke) {
        return stocke != null && stocke.matches("[0-9a-f]{64}");
    }

    private static byte[] deriver(String motDePasse, byte[] sel, int iterations) {
        try {
            PBEKeySpec spec = new PBEKeySpec(motDePasse.toCharArray(), sel, iterations, BITS);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 indisponible", e);
        }
    }

    static String sha256(String texte) {
        try {
            StringBuilder hex = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(texte.getBytes(StandardCharsets.UTF_8))) {
                hex.append(Character.forDigit((b >> 4) & 0xf, 16)).append(Character.forDigit(b & 0xf, 16));
            }
            return hex.toString();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("SHA-256 indisponible", e);
        }
    }
}
