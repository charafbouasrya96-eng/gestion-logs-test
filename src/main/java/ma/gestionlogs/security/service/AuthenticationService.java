
package ma.gestionlogs.security.service;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import ma.gestionlogs.security.audit.SecurityAuditEvent;
import ma.gestionlogs.security.audit.SecurityAuditExecutor;
import ma.gestionlogs.security.model.Role;
import ma.gestionlogs.security.model.User;
import ma.gestionlogs.security.repository.UserRepository;

public class AuthenticationService {

    private final UserRepository userRepository;
    private final PasswordService passwordService;
    private final JwtService jwtService;
    private final SecurityAuditExecutor auditExecutor;

    public AuthenticationService(
            UserRepository userRepository,
            PasswordService passwordService,
            JwtService jwtService,
            SecurityAuditExecutor auditExecutor) {

        this.userRepository = Objects.requireNonNull(userRepository);
        this.passwordService = Objects.requireNonNull(passwordService);
        this.jwtService = Objects.requireNonNull(jwtService);
        this.auditExecutor = Objects.requireNonNull(auditExecutor);
    }

    /**
     * Inscription d'un nouvel utilisateur.
     * Le rôle USER est attribué automatiquement.
     */
    public User register(String username, String email, String password) {

        username = normalizeUsername(username);
        email = normalizeEmail(email);

        validateRegistration(username, email, password);

        if (userRepository.findByUsername(username).isPresent()) {
            audit(username, "REGISTER", "FAILURE");
            throw new IllegalArgumentException(
                    "Ce nom d'utilisateur est déjà utilisé.");
        }

        if (userRepository.findByEmail(email).isPresent()) {
            audit(username, "REGISTER", "FAILURE");
            throw new IllegalArgumentException(
                    "Cette adresse email est déjà utilisée.");
        }

        String salt = passwordService.generateSalt();
        String passwordHash = passwordService.hashPassword(password, salt);

        User user = new User(
                username,
                email,
                passwordHash,
                salt,
                Role.USER
        );

        User savedUser = userRepository.save(user);

        audit(username, "REGISTER", "SUCCESS");

        return savedUser;
    }

    /**
     * Vérifie les identifiants et retourne l'utilisateur authentifié.
     */
    public Optional<User> authenticate(String email, String password) {

        String normalizedEmail = normalizeEmail(email);

        if (normalizedEmail.isBlank()
                || password == null
                || password.isBlank()) {
            audit("UNKNOWN", "LOGIN", "FAILURE");
            return Optional.empty();
        }

        Optional<User> optionalUser =
                userRepository.findByEmail(normalizedEmail);

        if (optionalUser.isEmpty()) {
            audit(normalizedEmail, "LOGIN", "FAILURE");
            return Optional.empty();
        }

        User user = optionalUser.get();

        if (!user.isEnabled()) {
            audit(user.getUsername(), "LOGIN", "DISABLED");
            return Optional.empty();
        }

        boolean passwordValid = passwordService.verifyPassword(
                password,
                user.getSalt(),
                user.getPasswordHash()
        );

        if (!passwordValid) {
            audit(user.getUsername(), "LOGIN", "FAILURE");
            return Optional.empty();
        }

        audit(user.getUsername(), "LOGIN", "SUCCESS");

        return Optional.of(user);
    }

    /**
     * Authentifie l'utilisateur et génère son JWT.
     */
    public Optional<String> login(String email, String password) {

        return authenticate(email, password)
                .map(jwtService::generateToken);
    }

    private void validateRegistration(
            String username,
            String email,
            String password) {

        if (username.isBlank()) {
            throw new IllegalArgumentException(
                    "Le nom d'utilisateur est obligatoire.");
        }

        if (email.isBlank() || !email.matches(
        		"^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            throw new IllegalArgumentException(
                    "Adresse email invalide.");
        }

        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException(
                    "Le mot de passe doit contenir au moins 8 caractères.");
        }
    }

    private String normalizeUsername(String username) {
        return username == null ? "" : username.trim();
    }

    private String normalizeEmail(String email) {
        return email == null
                ? ""
                : email.trim().toLowerCase(Locale.ROOT);
    }

    private void audit(String username, String action, String status) {

    	SecurityAuditEvent event = new SecurityAuditEvent(
    	        username,
    	        action,
    	        status
    	);

        auditExecutor.submit(event);
    }
}
