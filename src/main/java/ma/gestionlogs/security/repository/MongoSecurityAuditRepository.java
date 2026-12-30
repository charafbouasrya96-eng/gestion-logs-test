
package ma.gestionlogs.security.repository;

import java.util.Date;
import java.util.Objects;

import org.bson.Document;

import com.mongodb.client.MongoCollection;

import ma.gestionlogs.security.audit.AuditEventHandler;
import ma.gestionlogs.security.audit.SecurityAuditEvent;

public class MongoSecurityAuditRepository
        implements AuditEventHandler<SecurityAuditEvent> {

    private final MongoCollection<Document> collection;

    public MongoSecurityAuditRepository(
            MongoCollection<Document> collection) {

        this.collection = Objects.requireNonNull(collection);
    }

    @Override
    public void handle(SecurityAuditEvent event) {

        Document document = new Document()
                .append("username", event.getUsername())
                .append("action", event.getAction())
                .append("status", event.getStatus())
                .append("timestamp", Date.from(event.getTimestamp()));

        collection.insertOne(document);
    }
}
