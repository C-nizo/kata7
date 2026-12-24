package software.ulpgc.katas;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;

public class Main {

    private static final String BASE_URL = "http://localhost:8090";

    static void main() throws InterruptedException {
        try (HttpClient client = HttpClient.newHttpClient()) {
            while (true) {
                int number = ThreadLocalRandom.current().nextInt(1, 101);

                check(client, "v1", number);
                check(client, "v2", number);

                Thread.sleep(1000);
            }
        }
    }

    private static void check(HttpClient client, String version, int number)
            throws InterruptedException {

        HttpRequest request = request(version, number);

        try {
            HttpResponse<String> response = client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            System.out.println(formatResponse(version, number, response));

        } catch (IOException exception) {
            System.out.println(
                    "[" + version + "] divisores(" + number + ")" +
                            " | Error: " + exception.getMessage()
            );
        }
    }
    static HttpRequest request(String version, int number) {
        return HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/" + version + "/divisors/" + number))
                .timeout(Duration.ofSeconds(5))
                .GET()
                .build();
    }

    static String formatResponse(String version, int number, HttpResponse<String> response) {
        String node = response.headers().firstValue("X-Node").orElse("desconocido");
        return "[" + version + " | réplica=" + node + "] " +
                "divisores(" + number + ") = " + response.body() +
                " | HTTP " + response.statusCode();
    }
}
