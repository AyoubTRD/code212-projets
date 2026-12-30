package ma.uca.code212;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/** Small in-process HTTP provider used only for Pact verification. */
final class BuildResultTestProvider implements AutoCloseable {
    private static final String RESPONSE = """
        {"commit":"0123456789abcdef0123456789abcdef01234567","buildNumber":14,"passed":true}
        """;
    private static final String RESPONSE_WITHOUT_COMMIT = """
        {"buildNumber":14,"passed":true}
        """;

    private final HttpServer server;

    BuildResultTestProvider() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/build-result", exchange -> {
            try (exchange) {
                int status = "GET".equals(exchange.getRequestMethod()) ? 200 : 405;
                if (status == 405) {
                    exchange.getResponseHeaders().set("Allow", "GET");
                }
                String response = Boolean.getBoolean("pact.test.omitCommit")
                    ? RESPONSE_WITHOUT_COMMIT : RESPONSE;
                String content = status == 200 ? response : "Method not allowed\n";
                byte[] body = content.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", status == 200
                    ? "application/json" : "text/plain; charset=UTF-8");
                exchange.sendResponseHeaders(status, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        server.start();
    }

    int port() {
        return server.getAddress().getPort();
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
