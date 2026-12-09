package messenger;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;

import java.net.InetSocketAddress;
import java.net.URLDecoder;

import java.nio.charset.StandardCharsets;

import java.util.HashMap;
import java.util.Map;

public class MessengerServer {

    private final MessengerService service =
            new MessengerService();

    public void start() throws IOException {

        InetSocketAddress address =
                new InetSocketAddress("127.0.0.1", 7080);

        HttpServer server = HttpServer.create(address, 0);

        server.createContext("/api/", this::handleApi);

        server.createContext("/", this::handlePage);

        server.start();

        System.out.println(
                "Open http://127.0.0.1:7080"
        );

        System.out.println(
                "Keep Java running while using the page."
        );
    }

    private synchronized void handleApi(
            HttpExchange exchange
    ) throws IOException {

        try {

            if (!exchange.getRequestMethod().equals("POST")) {

                reply(exchange, 405, "Use POST.");

                return;
            }

            Map<String, String> form = readForm(exchange);

            String path = exchange.getRequestURI().getPath();

            String result;

            switch (path) {

                case "/api/keys":

                    result = service.generate(
                            number(form, "p"),
                            number(form, "q"),
                            number(form, "e")
                    );

                    break;

                case "/api/encrypt":

                    result = service.encrypt(
                            form.getOrDefault("message", "")
                    );

                    break;

                case "/api/send":

                    result = service.send();

                    break;

                case "/api/decrypt":

                    result = service.decrypt();

                    break;

                case "/api/trace":

                    result = service.getTrace();

                    break;

                default:

                    reply(exchange, 404, "Unknown action.");

                    return;
            }

            reply(exchange, 200, result);

        } catch (
                IllegalArgumentException
                | IllegalStateException exception
        ) {

            reply(exchange, 400, exception.getMessage());

        } catch (RuntimeException exception) {

            exception.printStackTrace();

            reply(
                    exchange,
                    500,
                    "Unexpected server error."
            );

        } finally {
            exchange.close();
        }
    }

    private long number(
            Map<String, String> form,
            String name
    ) {

        try {

            String value = form.getOrDefault(name, "").trim();

            return Long.parseLong(value);

        } catch (NumberFormatException exception) {

            throw new IllegalArgumentException(
                    name + " must be a whole number."
            );
        }
    }

    private Map<String, String> readForm(
            HttpExchange exchange
    ) throws IOException {

        byte[] bytes = exchange.getRequestBody()
                .readNBytes(8193);

        if (bytes.length > 8192) {
            throw new IllegalArgumentException(
                    "Request is too large."
            );
        }

        String body = new String(
                bytes,
                StandardCharsets.UTF_8
        );

        Map<String, String> form = new HashMap<>();

        if (body.isEmpty()) {
            return form;
        }

        for (String part : body.split("&")) {

            String[] pair = part.split("=", 2);

            String key = URLDecoder.decode(
                    pair[0],
                    StandardCharsets.UTF_8
            );

            String value = "";

            if (pair.length == 2) {

                value = URLDecoder.decode(
                        pair[1],
                        StandardCharsets.UTF_8
                );
            }

            form.put(key, value);
        }

        return form;
    }

    private void reply(
            HttpExchange exchange,
            int status,
            String text
    ) throws IOException {

        byte[] bytes = text.getBytes(
                StandardCharsets.UTF_8
        );

        send(exchange, status, "text/plain", bytes);
    }

    private void handlePage(
            HttpExchange exchange
    ) throws IOException {

        try {

            if (!exchange.getRequestMethod().equals("GET")) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }

            String path = exchange.getRequestURI().getPath();

            String type;

            switch (path) {

                case "/":
                    path = "/index.html";
                    type = "text/html";
                    break;

                case "/app.css":
                    type = "text/css";
                    break;

                case "/app.js":
                    type = "text/javascript";
                    break;

                default:
                    exchange.sendResponseHeaders(404, -1);
                    return;
            }

            try (
                    var file = getClass().getResourceAsStream(
                            "/web" + path
                    )
            ) {

                if (file == null) {
                    exchange.sendResponseHeaders(404, -1);
                    return;
                }

                send(
                        exchange,
                        200,
                        type,
                        file.readAllBytes()
                );
            }

        } finally {
            exchange.close();
        }
    }

    private void send(
            HttpExchange exchange,
            int status,
            String type,
            byte[] bytes
    ) throws IOException {

        exchange.getResponseHeaders().set(
                "Content-Type",
                type + "; charset=utf-8"
        );

        exchange.getResponseHeaders().set(
                "Cache-Control",
                "no-store"
        );

        exchange.sendResponseHeaders(status, bytes.length);

        exchange.getResponseBody().write(bytes);
    }
}