
package ma.gestionlogs.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class AppConfig {

    private static final Properties PROPERTIES = new Properties();

    static {
        try (InputStream input =
                AppConfig.class.getClassLoader()
                    .getResourceAsStream("application.properties")) {

            if (input == null) {
                throw new IllegalStateException(
                    "application.properties introuvable."
                );
            }

            PROPERTIES.load(input);

        } catch (IOException e) {
            throw new IllegalStateException(
                "Impossible de charger la configuration.", e
            );
        }
    }

    public static String get(String key) {
        String value = PROPERTIES.getProperty(key);

        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                "Propriété manquante : " + key
            );
        }

        return value.trim();
    }

    public static long getLong(String key) {
        return Long.parseLong(get(key));
    }
}
