package se.ateaapps.hig.vfuportal.nextapp.login;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;

public final class LegacyPassword {
    private static final SecureRandom RANDOM = new SecureRandom();
    private LegacyPassword() {}

    static boolean matches(String password, String stored) {
        if (stored == null || stored.isEmpty()) return false;

        String[] parts = stored.split(":", -1);
        if (parts.length != 3) return false;

        try {
            int iterations = Integer.parseInt(parts[0]);
            byte[] salt = HexFormat.of().parseHex(parts[1]);
            byte[] expected = HexFormat.of().parseHex(parts[2]);
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, expected.length * Byte.SIZE);
            try {
                byte[] actual = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).getEncoded();
                return MessageDigest.isEqual(expected, actual);
            } finally {
                spec.clearPassword();
            }
        } catch (IllegalArgumentException | GeneralSecurityException e) {
            return false;
        }
    }

    public static String newPassword() {
        byte[] random = new byte[18];
        RANDOM.nextBytes(random);
        return java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(random);
    }

    public static String hash(String password) {
        byte[] salt = new byte[24];
        RANDOM.nextBytes(salt);
        int iterations = 120_000;
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, 256);
        try {
            byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).getEncoded();
            return iterations + ":" + HexFormat.of().formatHex(salt) + ":" + HexFormat.of().formatHex(hash);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Lösenordet kunde inte skyddas.", exception);
        } finally {
            spec.clearPassword();
        }
    }
}
