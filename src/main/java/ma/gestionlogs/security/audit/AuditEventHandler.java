
package ma.gestionlogs.security.audit;

@FunctionalInterface
public interface AuditEventHandler<T> {

    void handle(T event);
}
