
package ma.gestionlogs.api;

import java.io.IOException;
import java.net.InetSocketAddress;

import com.sun.net.httpserver.HttpServer;

import ma.gestionlogs.api.controller.AnomalyController;
import ma.gestionlogs.api.controller.AuthenticationController;
import ma.gestionlogs.api.controller.HealthController;
import ma.gestionlogs.api.controller.LogController;
import ma.gestionlogs.api.controller.StatisticsController;

import ma.gestionlogs.api.service.AnomalyService;
import ma.gestionlogs.api.service.HealthService;
import ma.gestionlogs.api.service.LogService;
import ma.gestionlogs.api.service.StatisticsService;

import ma.gestionlogs.repository.AnomalyRepository;
import ma.gestionlogs.repository.LogRepository;
import ma.gestionlogs.repository.MongoAnomalyRepository;
import ma.gestionlogs.repository.MongoConnection;
import ma.gestionlogs.repository.MongoLogRepository;

import ma.gestionlogs.security.audit.SecurityAuditExecutor;
import ma.gestionlogs.security.filter.JwtAuthenticationHandler;
import ma.gestionlogs.security.model.Role;
import ma.gestionlogs.security.repository.MongoSecurityAuditRepository;
import ma.gestionlogs.security.repository.UserRepository;
import ma.gestionlogs.security.service.AuthenticationService;
import ma.gestionlogs.security.service.JwtService;
import ma.gestionlogs.security.service.PasswordService;

public class ApiServer {

    private static final int PORT = 8080;

    public static void main(String[] args) throws IOException {

        MongoConnection mongo = new MongoConnection();

        if (!mongo.ping()) {
            System.err.println(
                    "MongoDB inaccessible : vérifiez que le service est démarré."
            );
            mongo.close();
            return;
        }

        // Repositories existants
        LogRepository logRepository =
                new MongoLogRepository(mongo.getLogsCollection());

        AnomalyRepository anomalyRepository =
                new MongoAnomalyRepository(mongo.getAnomaliesCollection());

        // Repository des utilisateurs
        UserRepository userRepository =
                new UserRepository(mongo.getUsersCollection());

        // Audit de sécurité asynchrone
        MongoSecurityAuditRepository auditRepository =
                new MongoSecurityAuditRepository(
                        mongo.getSecurityAuditCollection()
                );

        SecurityAuditExecutor auditExecutor =
                new SecurityAuditExecutor(auditRepository);

        // Services de sécurité
        PasswordService passwordService = new PasswordService();
        JwtService jwtService = new JwtService();

        AuthenticationService authenticationService =
                new AuthenticationService(
                        userRepository,
                        passwordService,
                        jwtService,
                        auditExecutor
                );

        // Services métier existants
        HealthService healthService = new HealthService(mongo);
        LogService logService = new LogService(logRepository);
        AnomalyService anomalyService =
                new AnomalyService(anomalyRepository);

        StatisticsService statisticsService =
                new StatisticsService(
                        logRepository,
                        anomalyRepository
                );

        // Création du serveur HTTP
        HttpServer server = HttpServer.create(
                new InetSocketAddress("localhost", PORT),
                0
        );

        // Endpoint public
        server.createContext(
                "/api/health",
                new HealthController(healthService)
        );

        // Authentification publique
        server.createContext(
                "/api/auth/",
                new AuthenticationController(authenticationService)
        );

        // Endpoints protégés par JWT
        server.createContext(
                "/api/logs",
                new JwtAuthenticationHandler(
                        new LogController(logService),
                        jwtService,
                        Role.USER,
                        Role.ADMIN
                )
        );

        server.createContext(
                "/api/anomalies",
                new JwtAuthenticationHandler(
                        new AnomalyController(anomalyService),
                        jwtService,
                        Role.USER,
                        Role.ADMIN
                )
        );

        // Statistiques réservées à ADMIN
        server.createContext(
                "/api/statistics",
                new JwtAuthenticationHandler(
                        new StatisticsController(statisticsService),
                        jwtService,
                        Role.ADMIN
                )
        );

        // Arrêt propre du serveur, de l'audit et de MongoDB
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {

            System.out.println("Arrêt du serveur API...");

            server.stop(0);
            auditExecutor.shutdown();
            mongo.close();

            System.out.println("Serveur API arrêté.");
        }));

        server.start();

        System.out.println("API démarrée : http://localhost:" + PORT);
        System.out.println("Health       : http://localhost:" + PORT + "/api/health");
        System.out.println("Authentification : http://localhost:" + PORT + "/api/auth/");
        System.out.println("Logs         : http://localhost:" + PORT + "/api/logs");
        System.out.println("Anomalies    : http://localhost:" + PORT + "/api/anomalies");
        System.out.println("Statistiques : http://localhost:" + PORT + "/api/statistics");
    }
}
