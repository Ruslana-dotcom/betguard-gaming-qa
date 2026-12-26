package portfolio.stub;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A tiny stand-in for the gaming platform API so the tests can run on any machine.
 * Keeps everything in memory and uses only the JDK.
 */
public class FakeGamingApi {

    private static final BigDecimal DEPOSIT_LIMIT = new BigDecimal("1000.00");

    private final Map<String, List<BigDecimal>> ledger = new HashMap<>(Map.of(
            "wlt-1001", new ArrayList<>(List.of(new BigDecimal("100.00"), new BigDecimal("-20.00"))),
            "wlt-1002", new ArrayList<>()));

    public static HttpServer start(int port) throws IOException {
        FakeGamingApi api = new FakeGamingApi();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/", api::handle);
        server.start();
        return server;
    }

    public static void main(String[] args) throws IOException {
        start(8089);
        System.out.println("Fake API is running on http://localhost:8089 (Ctrl+C to stop)");
    }

    private void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);

        if (method.equals("POST") && path.equals("/api/sessions")) {
            startSession(exchange, body);
            return;
        }

        String[] parts = path.split("/");
        if (parts.length < 4 || !parts[2].equals("wallets") || !ledger.containsKey(parts[3])) {
            error(exchange, 404, "NOT_FOUND", "No such endpoint or wallet");
            return;
        }
        List<BigDecimal> entries = ledger.get(parts[3]);
        String resource = parts.length > 4 ? parts[4] : "";

        if (method.equals("GET") && resource.isEmpty()) {
            BigDecimal balance = entries.stream().reduce(new BigDecimal("0.00"), BigDecimal::add);
            send(exchange, 200, "{\"currency\":\"EUR\",\"balance\":" + balance + "}");
        } else if (method.equals("GET") && resource.equals("transactions")) {
            String items = IntStream.range(0, entries.size())
                    .mapToObj(i -> "{\"reference\":\"txn-" + i + "\",\"currency\":\"EUR\",\"amount\":"
                            + entries.get(i) + "}")
                    .collect(Collectors.joining(","));
            send(exchange, 200, "{\"items\":[" + items + "]}");
        } else if (method.equals("POST") && resource.equals("deposits")) {
            deposit(exchange, entries, number(body, "amount"));
        } else {
            error(exchange, 404, "NOT_FOUND", "No such endpoint");
        }
    }

    // Simplified: the limit applies to a single deposit, not to a daily or monthly total.
    private void deposit(HttpExchange exchange, List<BigDecimal> entries, BigDecimal amount) throws IOException {
        if (amount.signum() <= 0) {
            error(exchange, 400, "INVALID_REQUEST", "Amount must be positive");
        } else if (amount.compareTo(DEPOSIT_LIMIT) > 0) {
            error(exchange, 422, "DEPOSIT_LIMIT_EXCEEDED", "Deposit is above the limit");
        } else {
            entries.add(amount.setScale(2));
            send(exchange, 201, "{\"status\":\"ACCEPTED\"}");
        }
    }

    private void startSession(HttpExchange exchange, String body) throws IOException {
        if (field(body, "playerId").equals("usr-demo-004")) {
            error(exchange, 403, "ACCOUNT_SELF_EXCLUDED", "Play is not available for this account");
        } else {
            send(exchange, 201, "{\"sessionId\":\"" + UUID.randomUUID() + "\",\"status\":\"ACTIVE\"}");
        }
    }

    private static String field(String body, String name) {
        Matcher m = Pattern.compile("\"" + name + "\"\\s*:\\s*(?:\"([^\"]*)\"|(-?[0-9.]+))").matcher(body);
        if (!m.find()) {
            return "";
        }
        return m.group(1) != null ? m.group(1) : m.group(2);
    }

    private static BigDecimal number(String body, String name) {
        String value = field(body, name);
        return value.isEmpty() ? BigDecimal.ZERO : new BigDecimal(value);
    }

    private static void error(HttpExchange exchange, int status, String code, String message) throws IOException {
        send(exchange, status, "{\"code\":\"" + code + "\",\"message\":\"" + message + "\"}");
    }

    private static void send(HttpExchange exchange, int status, String json) throws IOException {
        respond(exchange, status, "application/json", json);
    }

    private static void respond(HttpExchange exchange, int status, String type, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", type);
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
