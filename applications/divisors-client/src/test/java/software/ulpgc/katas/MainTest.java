package software.ulpgc.katas;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class MainTest {

    @ParameterizedTest
    @ValueSource(strings = {"v1", "v2"})
    void buildsDivisorsRequest(String version) {
        HttpRequest request = Main.request(version, 12);
        assertEquals(URI.create("http://localhost:8090/" + version + "/divisors/12"), request.uri());
        assertEquals("GET", request.method());
        assertEquals(Duration.ofSeconds(5), request.timeout().orElseThrow());
    }

    @Test
    void formatsResponseWithNode() throws Exception {
        assertEquals("[v1 | réplica=v1-x] divisores(12) = [1,2,3,4,6,12] | HTTP 200",
                formattedResponse("v1-x", 200, "[1,2,3,4,6,12]"));
    }

    @Test
    void formatsResponseWithoutNode() throws Exception {
        assertEquals("[v1 | réplica=desconocido] divisores(12) = error | HTTP 503",
                formattedResponse(null, 503, "error"));
    }

    private String formattedResponse(String node, int status, String body) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            if (node != null) exchange.getResponseHeaders().set("X-Node", node);
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            try (var output = exchange.getResponseBody()) {
                output.write(bytes);
            }
        });
        server.start();
        try (HttpClient client = HttpClient.newHttpClient()) {
            var request = HttpRequest.newBuilder(
                    URI.create("http://127.0.0.1:" + server.getAddress().getPort())).GET().build();
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            return Main.formatResponse("v1", 12, response);
        } finally {
            server.stop(0);
        }
    }
}
