package ma.gestionlogs.api;

import java.io.IOException;
import java.net.InetSocketAddress;

import com.sun.net.httpserver.HttpServer;

import ma.gestionlogs.api.controller.HealthController;
import ma.gestionlogs.api.service.HealthService;
import ma.gestionlogs.repository.MongoConnection;

public class ApiServer {

    private static final int PORT = 8080;

    public static void main(String[] args) throws IOException {
        MongoConnection mongo = new MongoConnection();
        Runtime.getRuntime().addShutdownHook(new Thread(mongo::close));

        HealthService healthService = new HealthService(mongo::ping);

        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", PORT), 0);
        server.createContext("/api/health", new HealthController(healthService));
        server.start();

        System.out.println("API demarree : http://localhost:" + PORT + "/api/health");
    }
}