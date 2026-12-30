
package ma.gestionlogs.security.util;

import java.security.SecureRandom;
import java.util.Base64;

public final class JwtSecretGenerator {

    private static final int KEY_LENGTH = 32;

    private JwtSecretGenerator() {
        // Classe utilitaire : pas d'instanciation.
    }

    public static String generate() {

        byte[] key = new byte[KEY_LENGTH];

        SecureRandom secureRandom = new SecureRandom();
        secureRandom.nextBytes(key);

        return Base64.getEncoder().encodeToString(key);
    }

    public static void main(String[] args) {
        System.out.println("Nouvelle clé JWT :");
        System.out.println(generate());
    }
}
