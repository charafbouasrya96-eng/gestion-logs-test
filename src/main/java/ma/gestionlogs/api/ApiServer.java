package ma.gestionlogs.api;

import java.io.IOException;
import java.net.InetSocketAddress;

import com.sun.net.httpserver.HttpServer;

import ma.gestionlogs.api.controller.AnomalyController;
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

public class ApiServer {

    private static final int PORT = 8080;

    public static void main(String[] args) throws IOException {
        MongoConnection mongo = new MongoConnection();
        if (!mongo.ping()) {
            System.err.println("MongoDB inaccessible : verifiez que le service MongoDB est demarre. Arret de l'API.");
            mongo.close();
            return;
        }
        Runtime.getRuntime().addShutdownHook(new Thread(mongo::close));

        LogRepository logRepository = new MongoLogRepository(mongo.getLogsCollection());
        AnomalyRepository anomalyRepository =
                new MongoAnomalyRepository(mongo.getAnomaliesCollection());

        HealthService healthService = new HealthService(mongo);
        LogService logService = new LogService(logRepository);
        AnomalyService anomalyService = new AnomalyService(anomalyRepository);
        StatisticsService statisticsService =
                new StatisticsService(logRepository, anomalyRepository);

        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", PORT), 0);
        server.createContext("/api/health", new HealthController(healthService));
        server.createContext("/api/logs", new LogController(logService));
        server.createContext("/api/anomalies", new AnomalyController(anomalyService));
        server.createContext("/api/statistics", new StatisticsController(statisticsService));
        server.start();

        System.out.println("API demarree : http://localhost:" + PORT + "/api/health");
        System.out.println("Logs        : http://localhost:" + PORT + "/api/logs");
        System.out.println("Anomalies   : http://localhost:" + PORT + "/api/anomalies");
        System.out.println("Statistiques: http://localhost:" + PORT + "/api/statistics");
    }
}