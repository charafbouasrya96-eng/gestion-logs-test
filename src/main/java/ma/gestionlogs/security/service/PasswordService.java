package ma.gestionlogs.security.service;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class PasswordService {

    private static final int ITERATIONS = 310000;
    private static final int KEY_LENGTH = 256;
    private static final int SALT_LENGTH = 16;

    private final SecureRandom secureRandom = new SecureRandom();

    public String generateSalt() {

        byte[] salt = new byte[SALT_LENGTH];
        secureRandom.nextBytes(salt);

        return Base64.getEncoder().encodeToString(salt);
    }

    public String hashPassword(String password, String salt) {

        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException(
                "Le mot de passe ne peut pas être vide."
            );
        }

        byte[] saltBytes = Base64.getDecoder().decode(salt);

        PBEKeySpec spec = new PBEKeySpec(
            password.toCharArray(),
            saltBytes,
            ITERATIONS,
            KEY_LENGTH
        );

        try {
            SecretKeyFactory factory =
                SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");

            byte[] hash = factory.generateSecret(spec).getEncoded();

            return Base64.getEncoder().encodeToString(hash);

        } catch (Exception e) {
            throw new IllegalStateException(
                "Erreur lors du hachage du mot de passe.", e
            );

        } finally {
            spec.clearPassword();
        }
    }

    public boolean verifyPassword(
            String password,
            String salt,
            String expectedHash) {

        if (password == null || salt == null || expectedHash == null) {
            return false;
        }

        String calculatedHash = hashPassword(password, salt);

        byte[] calculatedBytes =
            Base64.getDecoder().decode(calculatedHash);

        byte[] expectedBytes =
            Base64.getDecoder().decode(expectedHash);

        return MessageDigest.isEqual(calculatedBytes, expectedBytes);
    }
}