import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

public class StoreServer {

    private static final int PORT = Integer.parseInt(
        System.getenv().getOrDefault("PORT", "8080")
    );

    private static final double GST_RATE = 0.05;

    private static class Product {
        final int id;
        final String name;
        final String category;
        final double price;
        final String description;
        final String emoji;

        Product(int id, String name, String category,
                double price, String description, String emoji) {
            this.id = id;
            this.name = name;
            this.category = category;
            this.price = price;
            this.description = description;
            this.emoji = emoji;
        }

        String toJson() {
            return String.format(Locale.US,
                "{\"id\":%d,\"name\":\"%s\",\"category\":\"%s\",\"price\":%.2f,\"description\":\"%s\",\"emoji\":\"%s\"}",
                id, escape(name), escape(category), price,
                escape(description), escape(emoji));
        }
    }

    private static final List<Product> PRODUCTS = Arrays.asList(
        new Product(1, "Wireless Headphones", "Audio", 1499,
            "Comfortable sound for everyday listening.", "🎧"),
        new Product(2, "Smart Watch", "Wearables", 2299,
            "Track your day and stay connected.", "⌚"),
        new Product(3, "Bluetooth Speaker", "Audio", 1199,
            "Compact speaker with rich sound.", "🔊"),
        new Product(4, "Travel Backpack", "Accessories", 999,
            "A practical bag for college and travel.", "🎒"),
        new Product(5, "Desk Lamp", "Home", 799,
            "A clean, adjustable desk light.", "💡"),
        new Product(6, "Wireless Mouse", "Accessories", 599,
            "Smooth and reliable wireless control.", "🖱️")
    );

    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(
            new InetSocketAddress(PORT), 0
        );

        server.createContext("/api/products", StoreServer::handleProducts);
        server.createContext("/api/bill", StoreServer::handleBill);
        server.createContext("/", StoreServer::handleStatic);

        server.setExecutor(null);
        server.start();

        System.out.println("E-Commerce Cart and Billing System is running.");
        System.out.println("Server port: " + PORT);
    }

    private static void handleProducts(HttpExchange exchange)
            throws IOException {

        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405,
                "{\"error\":\"Method not allowed\"}");
            return;
        }

        StringBuilder json = new StringBuilder("{\"products\":[");
        for (int i = 0; i < PRODUCTS.size(); i++) {
            if (i > 0) json.append(",");
            json.append(PRODUCTS.get(i).toJson());
        }

        json.append("]}");
        sendJson(exchange, 200, json.toString());
    }

    private static void handleBill(HttpExchange exchange)
            throws IOException {

        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405,
                "{\"error\":\"Method not allowed\"}");
            return;
        }

        String body = new String(
            exchange.getRequestBody().readAllBytes(),
            StandardCharsets.UTF_8
        );

        String customer = extractString(body, "customer");

        if (customer == null || customer.trim().isEmpty()) {
            customer = "Guest Customer";
        }

        List<int[]> requestedItems = extractItems(body);

        if (requestedItems.isEmpty()) {
            sendJson(exchange, 400,
                "{\"error\":\"Your cart is empty.\"}");
            return;
        }

        double subtotal = 0;
        StringBuilder itemJson = new StringBuilder("[");
        boolean first = true;

        for (int[] item : requestedItems) {
            Product product = findProduct(item[0]);
            int quantity = item[1];

            if (product == null || quantity < 1 || quantity > 99) {
                sendJson(exchange, 400,
                    "{\"error\":\"Invalid cart item.\"}");
                return;
            }

            double lineTotal = product.price * quantity;
            subtotal += lineTotal;

            if (!first) itemJson.append(",");
            first = false;

            itemJson.append(String.format(Locale.US,
                "{\"id\":%d,\"name\":\"%s\",\"price\":%.2f,\"quantity\":%d,\"lineTotal\":%.2f}",
                product.id, escape(product.name), product.price,
                quantity, lineTotal));
        }

        itemJson.append("]");

        double gst = subtotal * GST_RATE;
        double total = subtotal + gst;

        String result = String.format(Locale.US,
            "{\"customer\":\"%s\",\"items\":%s,\"subtotal\":%.2f,\"gstRate\":%.2f,\"gst\":%.2f,\"total\":%.2f}",
            escape(customer.trim()), itemJson,
            subtotal, GST_RATE, gst, total);

        sendJson(exchange, 200, result);
    }

    private static List<int[]> extractItems(String body) {
        List<int[]> items = new ArrayList<>();

        Matcher matcher = Pattern.compile(
            "\\{\\s*\"id\"\\s*:\\s*(\\d+)\\s*,\\s*\"quantity\"\\s*:\\s*(\\d+)\\s*\\}"
        ).matcher(body);

        while (matcher.find()) {
            items.add(new int[]{
                Integer.parseInt(matcher.group(1)),
                Integer.parseInt(matcher.group(2))
            });
        }

        return items;
    }

    private static String extractString(String body, String key) {
        Matcher matcher = Pattern.compile(
            "\"" + Pattern.quote(key) +
            "\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\""
        ).matcher(body);

        if (matcher.find()) {
            return matcher.group(1)
                .replace("\\\"", "\"")
                .replace("\\\\", "\\");
        }

        return null;
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", " ")
                    .replace("\r", " ");
    }

    private static Product findProduct(int id) {
        for (Product product : PRODUCTS) {
            if (product.id == id) return product;
        }
        return null;
    }

    private static void sendJson(
            HttpExchange exchange, int status, String json)
            throws IOException {

        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
            "Content-Type", "application/json; charset=utf-8"
        );

        exchange.getResponseHeaders().set("Cache-Control", "no-store");

        exchange.sendResponseHeaders(status, bytes.length);

        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private static void handleStatic(HttpExchange exchange)
            throws IOException {

        if ("HEAD".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(405, -1);
            exchange.close();
            return;
        }

        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(405, -1);
            exchange.close();
            return;
        }

        String path = exchange.getRequestURI().getPath();

        if (path.equals("/")) path = "/index.html";

        Path root = Paths.get("public").toAbsolutePath().normalize();
        Path file = root.resolve(path.substring(1)).normalize();

        if (!file.startsWith(root) ||
            !Files.exists(file) ||
            Files.isDirectory(file)) {

            byte[] notFound =
                "404 - File not found".getBytes(StandardCharsets.UTF_8);

            exchange.sendResponseHeaders(404, notFound.length);

            try (OutputStream out = exchange.getResponseBody()) {
                out.write(notFound);
            }
            return;
        }

        String type = "text/plain; charset=utf-8";
        String lower = file.toString().toLowerCase(Locale.ROOT);

        if (lower.endsWith(".html")) {
            type = "text/html; charset=utf-8";
        } else if (lower.endsWith(".css")) {
            type = "text/css; charset=utf-8";
        } else if (lower.endsWith(".js")) {
            type = "application/javascript; charset=utf-8";
        }

        byte[] bytes = Files.readAllBytes(file);

        exchange.getResponseHeaders().set("Content-Type", type);
        exchange.sendResponseHeaders(200, bytes.length);

        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
                                    }
