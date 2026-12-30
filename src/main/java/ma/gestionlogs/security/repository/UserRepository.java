package ma.gestionlogs.security.repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.bson.Document;
import org.bson.types.ObjectId;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.ReplaceOptions;

import ma.gestionlogs.repository.generic.IGestion;
import ma.gestionlogs.security.model.Role;
import ma.gestionlogs.security.model.User;

public class UserRepository implements IGestion<User, String> {

    private final MongoCollection<Document> collection;

    public UserRepository(MongoCollection<Document> collection) {
        this.collection = collection;

        // Garantir l'unicité des emails et des usernames.
        collection.createIndex(
                Indexes.ascending("email"),
                new IndexOptions()
                        .unique(true)
                        .name("uniq_users_email")
        );

        collection.createIndex(
                Indexes.ascending("username"),
                new IndexOptions()
                        .unique(true)
                        .name("uniq_users_username")
        );
    }

    @Override
    public User save(User user) {

        if (user == null) {
            throw new IllegalArgumentException("L'utilisateur est obligatoire.");
        }

        if (user.getEmail() == null || user.getEmail().isBlank()) {
            throw new IllegalArgumentException("L'email est obligatoire.");
        }

        if (user.getUsername() == null || user.getUsername().isBlank()) {
            throw new IllegalArgumentException("Le username est obligatoire.");
        }

        if (user.getRole() == null) {
            throw new IllegalArgumentException("Le rôle est obligatoire.");
        }

        String normalizedEmail = user.getEmail().trim().toLowerCase();
        String normalizedUsername = user.getUsername().trim();

        user.setEmail(normalizedEmail);
        user.setUsername(normalizedUsername);

        if (user.getCreatedAt() == null) {
            user.setCreatedAt(Instant.now());
        }

        Document document = new Document()
                .append("username", user.getUsername())
                .append("email", user.getEmail())
                .append("passwordHash", user.getPasswordHash())
                .append("salt", user.getSalt())
                .append("role", user.getRole().name())
                .append("createdAt", user.getCreatedAt().toString())
                .append("enabled", user.isEnabled());

        if (user.getId() == null) {

            collection.insertOne(document);

            user.setId(
                    document.getObjectId("_id").toHexString()
            );

        } else {

            if (!ObjectId.isValid(user.getId())) {
                throw new IllegalArgumentException("ID utilisateur invalide.");
            }

            ObjectId objectId = new ObjectId(user.getId());
            document.put("_id", objectId);

            collection.replaceOne(
                    Filters.eq("_id", objectId),
                    document,
                    new ReplaceOptions().upsert(true)
            );
        }

        return user;
    }

    @Override
    public Optional<User> findById(String id) {

        if (id == null || !ObjectId.isValid(id)) {
            return Optional.empty();
        }

        Document document = collection.find(
                Filters.eq("_id", new ObjectId(id))
        ).first();

        return Optional.ofNullable(document).map(this::toUser);
    }

    public Optional<User> findByEmail(String email) {

        if (email == null || email.isBlank()) {
            return Optional.empty();
        }

        String normalizedEmail = email.trim().toLowerCase();

        Document document = collection.find(
                Filters.eq("email", normalizedEmail)
        ).first();

        return Optional.ofNullable(document).map(this::toUser);
    }

    public Optional<User> findByUsername(String username) {

        if (username == null || username.isBlank()) {
            return Optional.empty();
        }

        String normalizedUsername = username.trim();

        Document document = collection.find(
                Filters.eq("username", normalizedUsername)
        ).first();

        return Optional.ofNullable(document).map(this::toUser);
    }

    @Override
    public List<User> findAll() {

        List<User> users = new ArrayList<>();

        for (Document document : collection.find()) {
            users.add(toUser(document));
        }

        return users;
    }

    @Override
    public boolean deleteById(String id) {

        if (id == null || !ObjectId.isValid(id)) {
            return false;
        }

        return collection.deleteOne(
                Filters.eq("_id", new ObjectId(id))
        ).getDeletedCount() > 0;
    }

    private User toUser(Document document) {

        User user = new User();

        user.setId(
                document.getObjectId("_id").toHexString()
        );

        user.setUsername(document.getString("username"));
        user.setEmail(document.getString("email"));
        user.setPasswordHash(document.getString("passwordHash"));
        user.setSalt(document.getString("salt"));

        user.setRole(
                Role.valueOf(document.getString("role"))
        );

        user.setCreatedAt(
                Instant.parse(document.getString("createdAt"))
        );

        user.setEnabled(
                document.getBoolean("enabled", true)
        );

        return user;
    }
}