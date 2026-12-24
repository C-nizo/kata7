package software.ulpgc.katas.infrastructure;

import io.javalin.Javalin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.*;

class DivisorsServiceTest {

    @Test
    void respondsWithJsonAndNodeIdentity() throws Exception {
        withApp((client, base) -> {
            var response = get(client, base + "/divisors/12");
            assertEquals(200, response.statusCode());
            assertEquals("[1,2,3,4,6,12]", response.body());
            assertEquals("node-test", response.headers().firstValue("X-Node").orElseThrow());
            assertTrue(response.headers().firstValue("Content-Type").orElseThrow()
                    .startsWith("application/json"));
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-2", "abc", "2147483648"})
    void rejectsInvalidInputs(String number) throws Exception {
        withApp((client, base) -> {
            assertEquals(400, get(client, base + "/divisors/" + number).statusCode());
        });
    }

    @Test
    void respondsToHealthCheck() throws Exception {
        withApp((client, base) -> {
            var response = get(client, base + "/health");
            assertEquals(200, response.statusCode());
            assertEquals("OK", response.body());
        });
    }

    private void withApp(ServiceAssertion assertion) throws Exception {
        Javalin app = Main.createApp("node-test").start("127.0.0.1", 0);
        try (HttpClient client = HttpClient.newHttpClient()) {
            assertion.check(client, "http://127.0.0.1:" + app.port());
        } finally {
            app.stop();
        }
    }

    private HttpResponse<String> get(HttpClient client, String url) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create(url)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    @FunctionalInterface
    private interface ServiceAssertion {
        void check(HttpClient client, String base) throws Exception;
    }
}
