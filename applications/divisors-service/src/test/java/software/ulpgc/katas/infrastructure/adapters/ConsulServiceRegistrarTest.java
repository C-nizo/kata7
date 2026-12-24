package software.ulpgc.katas.infrastructure.adapters;

import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class ConsulServiceRegistrarTest {

    @Test
    void sendsRegistrationWithHealthCheck() throws Exception {
        AtomicReference<String> method = new AtomicReference<>();
        AtomicReference<String> type = new AtomicReference<>();
        AtomicReference<String> body = new AtomicReference<>();

        HttpServer consul = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        consul.createContext("/v1/agent/service/register", exchange -> {
            method.set(exchange.getRequestMethod());
            type.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        consul.start();
        try {
            new ConsulServiceRegistrar().register(addressOf(consul), "v1-x", "divisors-v1", 8081);
            assertEquals("PUT", method.get());
            assertEquals("application/json", type.get());
            var json = JsonParser.parseString(body.get()).getAsJsonObject();
            assertEquals("v1-x", json.get("ID").getAsString());
            assertEquals("divisors-v1", json.get("Name").getAsString());
            assertEquals("host.docker.internal", json.get("Address").getAsString());
            assertEquals(8081, json.get("Port").getAsInt());
            var check = json.getAsJsonObject("Check");
            assertEquals("http://host.docker.internal:8081/health", check.get("HTTP").getAsString());
            assertEquals("5s", check.get("Interval").getAsString());
            assertEquals("2s", check.get("Timeout").getAsString());
        } finally {
            consul.stop(0);
        }
    }

    @Test
    void reportsRejectedRegistration() throws Exception {
        HttpServer consul = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        consul.createContext("/v1/agent/service/register", exchange -> {
            exchange.getRequestBody().readAllBytes();
            exchange.sendResponseHeaders(503, -1);
            exchange.close();
        });
        consul.start();
        try {
            IOException error = assertThrows(IOException.class,
                    () -> new ConsulServiceRegistrar().register(addressOf(consul), "v1-x", "divisors-v1", 8081));
            assertTrue(error.getMessage().contains("503"));
        } finally {
            consul.stop(0);
        }
    }

    private String addressOf(HttpServer server) {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }
}
