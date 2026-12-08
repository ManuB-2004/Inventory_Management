import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import db.DBConnection;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

public class MainServer {
    private static final Map<String, UserAccount> SESSIONS = new ConcurrentHashMap<>();

    private static final String[] FALLBACK_PRODUCTS = {
        "{\"id\":1,\"name\":\"Wireless Bluetooth Headphones\",\"price\":99.99,\"image\":\"https://m.media-amazon.com/images/I/61K4azdo8BL._AC_SL1500_.jpg\",\"category\":\"Electronics\",\"stock\":18}",
        "{\"id\":2,\"name\":\"Stylish Backpack\",\"price\":49.99,\"image\":\"https://i.pinimg.com/originals/67/48/fe/6748feb7d802f3f95db5574680f3ad58.jpg\",\"category\":\"Apparel\",\"stock\":25}",
        "{\"id\":3,\"name\":\"Ergonomic Office Chair\",\"price\":199.99,\"image\":\"https://i.pinimg.com/736x/45/39/b2/4539b27f2a8c9b31f1de24acd515171e.jpg\",\"category\":\"Home & Garden\",\"stock\":7}",
        "{\"id\":4,\"name\":\"Digital Drawing Tablet\",\"price\":149.99,\"image\":\"https://c1.neweggimages.com/ProductImage/23-100-244-S07.jpg\",\"category\":\"Electronics\",\"stock\":12}",
        "{\"id\":5,\"name\":\"Men's Classic T-Shirt\",\"price\":19.99,\"image\":\"http://localhost:8080/images/05.png\",\"category\":\"Apparel\",\"stock\":30}",
        "{\"id\":6,\"name\":\"Gardening Tool Set\",\"price\":34.50,\"image\":\"http://localhost:8080/images/06.png\",\"category\":\"Home & Garden\",\"stock\":4}",
        "{\"id\":7,\"name\":\"Science Fiction Novel\",\"price\":12.99,\"image\":\"http://localhost:8080/images/07.png\",\"category\":\"Books\",\"stock\":15}",
        "{\"id\":8,\"name\":\"Smart Watch\",\"price\":120.00,\"image\":\"http://localhost:8080/images/08.png\",\"category\":\"Electronics\",\"stock\":3}",
        "{\"id\":9,\"name\":\"Women's Yoga Pants\",\"price\":29.99,\"image\":\"http://localhost:8080/images/09.png\",\"category\":\"Apparel\",\"stock\":22}",
        "{\"id\":10,\"name\":\"Coffee Maker\",\"price\":85.00,\"image\":\"http://localhost:8080/images/10.png\",\"category\":\"Home & Garden\",\"stock\":9}",
        "{\"id\":11,\"name\":\"Cookbook: Italian Cuisine\",\"price\":25.00,\"image\":\"http://localhost:8080/images/11.png\",\"category\":\"Books\",\"stock\":14}",
        "{\"id\":12,\"name\":\"4K LED Monitor\",\"price\":299.99,\"image\":\"http://localhost:8080/images/12.png\",\"category\":\"Electronics\",\"stock\":2}",
        "{\"id\":13,\"name\":\"Winter Jacket\",\"price\":75.50,\"image\":\"http://localhost:8080/images/13.png\",\"category\":\"Apparel\",\"stock\":11}",
        "{\"id\":14,\"name\":\"Decorative Wall Clock\",\"price\":39.99,\"image\":\"http://localhost:8080/images/14.png\",\"category\":\"Home & Garden\",\"stock\":0}",
        "{\"id\":15,\"name\":\"Mystery Thriller Novel\",\"price\":15.99,\"image\":\"http://localhost:8080/images/15.png\",\"category\":\"Books\",\"stock\":16}",
        "{\"id\":16,\"name\":\"Portable Power Bank\",\"price\":22.00,\"image\":\"http://localhost:8080/images/16.png\",\"category\":\"Electronics\",\"stock\":20}",
        "{\"id\":17,\"name\":\"Casual Sneakers\",\"price\":55.00,\"image\":\"http://localhost:8080/images/17.png\",\"category\":\"Apparel\",\"stock\":5}",
        "{\"id\":18,\"name\":\"Hand Mixer\",\"price\":45.00,\"image\":\"http://localhost:8080/images/18.png\",\"category\":\"Home & Garden\",\"stock\":8}",
        "{\"id\":19,\"name\":\"History of Ancient Rome\",\"price\":18.75,\"image\":\"http://localhost:8080/images/19.png\",\"category\":\"Books\",\"stock\":10}",
        "{\"id\":20,\"name\":\"Wireless Mouse\",\"price\":29.99,\"image\":\"http://localhost:8080/images/20.png\",\"category\":\"Electronics\",\"stock\":15}"
    };

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        server.createContext("/products", MainServer::handleProducts);
        server.createContext("/auth", MainServer::handleAuth);
        server.createContext("/order", MainServer::handleOrder);
        server.createContext("/orders", MainServer::handleUserOrders);
        server.createContext("/user/profile", MainServer::handleUserProfile);
        server.createContext("/user/profile/update", MainServer::handleUserProfileUpdate);
        server.createContext("/admin/products", MainServer::handleAdminProducts);
        server.createContext("/admin/products/update", MainServer::handleAdminProductUpdate);
        server.createContext("/admin/products/delete", MainServer::handleAdminProductDelete);
        server.createContext("/admin/products/stock", MainServer::handleAdminProductStock);
        server.createContext("/admin/orders", MainServer::handleAdminOrders);
        server.createContext("/admin/orders/status", MainServer::handleAdminOrderStatus);
        server.createContext("/admin/users", MainServer::handleAdminUsers);
        server.createContext("/admin/analytics", MainServer::handleAdminAnalytics);
        server.createContext("/images/", MainServer::handleImages);
        server.createContext("/", MainServer::handleRoot);

        server.setExecutor(Executors.newFixedThreadPool(12));
        server.start();
        System.out.println("Backend server started on http://localhost:8080");

        Executors.newSingleThreadExecutor().submit(() -> {
            try {
                ensureDatabaseSchema();
            } catch (Exception e) {
                System.err.println("Database setup warning: " + e.getMessage());
            }
        });
    }

    private static void handleRoot(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }
        sendText(exchange, 200, "Inventory Management API is running.");
    }

    private static void handleImages(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }

        String path = exchange.getRequestURI().getPath();
        String filename = path.substring(path.lastIndexOf('/') + 1);
        if (filename.isBlank() || filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            sendText(exchange, 400, "Invalid image request");
            return;
        }

        Path imagePath = resolveImagePath(filename);
        if (imagePath == null || !Files.exists(imagePath)) {
            sendText(exchange, 404, "Image not found");
            return;
        }

        String contentType = "image/png";
        if (filename.toLowerCase().endsWith(".jpg") || filename.toLowerCase().endsWith(".jpeg")) {
            contentType = "image/jpeg";
        } else if (filename.toLowerCase().endsWith(".webp")) {
            contentType = "image/webp";
        }

        byte[] bytes = Files.readAllBytes(imagePath);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.getResponseHeaders().set("Cache-Control", "public, max-age=86400");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static Path resolveImagePath(String filename) {
        Path[] candidates = new Path[]{
            Path.of("images", filename),
            Path.of("../images", filename),
            Path.of("c:/final_projects/inventory_management/images", filename)
        };
        for (Path p : candidates) {
            if (Files.exists(p)) {
                return p.toAbsolutePath().normalize();
            }
        }
        return null;
    }

    private static void handleProducts(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }

        try {
            List<String> products = fetchProductsFromDb();
            String response = "[" + String.join(",", products) + "]";
            sendText(exchange, 200, response, "application/json");
        } catch (Exception e) {
            String response = "[" + String.join(",", FALLBACK_PRODUCTS) + "]";
            sendText(exchange, 200, response, "application/json");
        }
    }

    private static void handleAuth(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }

        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendText(exchange, 405, "Method not allowed");
            return;
        }

        Map<String, String> form = parseForm(exchange);
        String action = form.getOrDefault("action", "");
        String name = form.getOrDefault("name", "").trim();
        String email = form.getOrDefault("email", "").trim().toLowerCase();
        String password = form.getOrDefault("password", "");
        String contactNumber = form.getOrDefault("contact_number", form.getOrDefault("phone", "")).trim();

        try {
            if ("register".equalsIgnoreCase(action)) {
                if (email.isBlank() || password.isBlank()) {
                    sendText(exchange, 400, "Missing required fields");
                    return;
                }

                boolean registered = registerUser(name, email, password, contactNumber);
                if (registered) {
                    sendText(exchange, 200, "Registered successfully");
                } else {
                    sendText(exchange, 409, "Email already exists");
                }
                return;
            }

            if ("login".equalsIgnoreCase(action)) {
                UserAccount user = loginUser(email, password);
                if (user != null) {
                    String token = UUID.randomUUID().toString();
                    SESSIONS.put(token, user);

                    sendText(exchange, 200, "{\"status\":\"Login success\",\"token\":"
                            + jsonString(token) + ",\"name\":" + jsonString(user.name)
                            + ",\"email\":" + jsonString(user.email) + ",\"role\":"
                            + jsonString(user.role) + ",\"contact_number\":"
                            + jsonString(user.contactNumber) + "}", "application/json");
                } else {
                    sendText(exchange, 401, "Invalid credentials");
                }
                return;
            }

            if ("logout".equalsIgnoreCase(action)) {
                String token = form.getOrDefault("token", "");
                if (!token.isBlank()) {
                    SESSIONS.remove(token);
                }
                sendText(exchange, 200, "Logged out successfully");
                return;
            }

            sendText(exchange, 400, "Invalid action");
        } catch (Exception e) {
            System.err.println("Authentication error: " + e.getMessage());
            sendText(exchange, 500, "Authentication error: " + e.getMessage());
        }
    }

    private static void handleOrder(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }

        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendText(exchange, 405, "Method not allowed");
            return;
        }

        Map<String, String> form = parseForm(exchange);
        String email = form.getOrDefault("email", "").trim().toLowerCase();
        String userName = form.getOrDefault("user_name", "User").trim();
        String shippingAddress = form.getOrDefault("shipping_address", "").trim();
        String productIdStr = form.getOrDefault("product_id", "0");
        String quantityStr = form.getOrDefault("quantity", "1");

        if (email.isBlank() || shippingAddress.isBlank()) {
            sendText(exchange, 400, "Email and shipping address are required");
            return;
        }

        try {
            int productId = Integer.parseInt(productIdStr);
            int quantity = Integer.parseInt(quantityStr);
            if (quantity <= 0) {
                sendText(exchange, 400, "Quantity must be greater than zero");
                return;
            }

            saveOrderWithStockDeduction(email, userName, shippingAddress, productId, quantity);
            sendText(exchange, 200, "Order placed successfully");
        } catch (IllegalStateException e) {
            sendText(exchange, 400, e.getMessage());
        } catch (NumberFormatException e) {
            sendText(exchange, 400, "Invalid product ID or quantity");
        } catch (Exception e) {
            System.err.println("Order error: " + e.getMessage());
            sendText(exchange, 500, "Failed to place order: " + e.getMessage());
        }
    }

    private static void handleUserOrders(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }

        Map<String, String> form = parseForm(exchange);
        String email = form.getOrDefault("email", "").trim().toLowerCase();

        if (email.isBlank()) {
            UserAccount authUser = getAuthenticatedUser(exchange, form);
            if (authUser != null) {
                email = authUser.email;
            }
        }

        if (email.isBlank()) {
            sendText(exchange, 400, "Email parameter is required");
            return;
        }

        try {
            List<String> orders = fetchUserOrders(email);
            sendText(exchange, 200, "[" + String.join(",", orders) + "]", "application/json");
        } catch (Exception e) {
            sendText(exchange, 500, "Unable to fetch orders: " + e.getMessage());
        }
    }

    private static void handleUserProfile(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }

        Map<String, String> form = parseForm(exchange);
        UserAccount user = getAuthenticatedUser(exchange, form);
        String email = form.getOrDefault("email", user != null ? user.email : "").trim().toLowerCase();

        if (email.isBlank()) {
            sendText(exchange, 401, "Authentication required");
            return;
        }

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT id, name, email, role, COALESCE(contact_number, '') as contact_number FROM users WHERE email = ?")) {
            statement.setString(1, email);
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    sendText(exchange, 404, "User not found");
                    return;
                }
                String json = "{\"id\":" + rs.getInt("id")
                        + ",\"name\":" + jsonString(rs.getString("name"))
                        + ",\"email\":" + jsonString(rs.getString("email"))
                        + ",\"role\":" + jsonString(rs.getString("role"))
                        + ",\"contact_number\":" + jsonString(rs.getString("contact_number"))
                        + "}";
                sendText(exchange, 200, json, "application/json");
            }
        } catch (Exception e) {
            sendText(exchange, 500, "Failed to load profile: " + e.getMessage());
        }
    }

    private static void handleUserProfileUpdate(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }

        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendText(exchange, 405, "Method not allowed");
            return;
        }

        Map<String, String> form = parseForm(exchange);
        UserAccount authUser = getAuthenticatedUser(exchange, form);
        String email = form.getOrDefault("email", authUser != null ? authUser.email : "").trim().toLowerCase();
        String name = form.getOrDefault("name", "").trim();
        String contactNumber = form.getOrDefault("contact_number", form.getOrDefault("phone", "")).trim();

        if (email.isBlank()) {
            sendText(exchange, 401, "Authentication required");
            return;
        }

        if (name.isBlank()) {
            sendText(exchange, 400, "Name is required");
            return;
        }

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE users SET name = ?, contact_number = ? WHERE email = ?")) {
            statement.setString(1, name);
            statement.setString(2, contactNumber);
            statement.setString(3, email);
            int updated = statement.executeUpdate();
            if (updated == 0) {
                sendText(exchange, 404, "User not found");
                return;
            }

            // Update session cache
            for (Map.Entry<String, UserAccount> entry : SESSIONS.entrySet()) {
                if (entry.getValue().email.equalsIgnoreCase(email)) {
                    SESSIONS.put(entry.getKey(), new UserAccount(name, email, entry.getValue().role, contactNumber));
                }
            }

            sendText(exchange, 200, "Profile updated successfully");
        } catch (Exception e) {
            sendText(exchange, 500, "Failed to update profile: " + e.getMessage());
        }
    }

    private static void handleAdminProducts(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }

        Map<String, String> form = parseForm(exchange);
        try {
            requireAdmin(exchange, form);
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendText(exchange, 405, "Method not allowed");
                return;
            }

            String name = form.getOrDefault("name", "").trim();
            String price = form.getOrDefault("price", "").trim();
            String image = form.getOrDefault("image", "").trim();
            String category = form.getOrDefault("category", "").trim();
            String stockStr = form.getOrDefault("stock", "15").trim();

            if (name.isBlank() || price.isBlank() || category.isBlank()) {
                sendText(exchange, 400, "Name, price and category are required");
                return;
            }

            int stock = Integer.parseInt(stockStr);
            addProduct(name, Double.parseDouble(price), image, category, stock);
            sendText(exchange, 201, "Product added successfully");
        } catch (SecurityException e) {
            sendText(exchange, 403, e.getMessage());
        } catch (NumberFormatException e) {
            sendText(exchange, 400, "Price and stock must be valid numbers");
        } catch (Exception e) {
            sendText(exchange, 500, "Unable to add product: " + e.getMessage());
        }
    }

    private static void handleAdminProductUpdate(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }

        Map<String, String> form = parseForm(exchange);
        try {
            requireAdmin(exchange, form);
            int id = Integer.parseInt(form.getOrDefault("id", "0"));
            String name = form.getOrDefault("name", "").trim();
            double price = Double.parseDouble(form.getOrDefault("price", "0"));
            String category = form.getOrDefault("category", "").trim();
            String image = form.getOrDefault("image", "").trim();
            int stock = Integer.parseInt(form.getOrDefault("stock", "0"));

            if (id <= 0 || name.isBlank() || price <= 0) {
                sendText(exchange, 400, "Valid product ID, name, and price are required");
                return;
            }

            updateProduct(id, name, price, image, category, stock);
            sendText(exchange, 200, "Product updated successfully");
        } catch (SecurityException e) {
            sendText(exchange, 403, e.getMessage());
        } catch (Exception e) {
            sendText(exchange, 500, "Unable to update product: " + e.getMessage());
        }
    }

    private static void handleAdminProductDelete(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }

        Map<String, String> form = parseForm(exchange);
        try {
            requireAdmin(exchange, form);
            int id = Integer.parseInt(form.getOrDefault("id", "0"));
            if (id <= 0) {
                sendText(exchange, 400, "Valid product ID required");
                return;
            }

            deleteProduct(id);
            sendText(exchange, 200, "Product deleted successfully");
        } catch (SecurityException e) {
            sendText(exchange, 403, e.getMessage());
        } catch (Exception e) {
            sendText(exchange, 500, "Unable to delete product: " + e.getMessage());
        }
    }

    private static void handleAdminProductStock(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }

        Map<String, String> form = parseForm(exchange);
        try {
            requireAdmin(exchange, form);
            int id = Integer.parseInt(form.getOrDefault("id", "0"));
            int delta = Integer.parseInt(form.getOrDefault("delta", "0"));
            if (id <= 0) {
                sendText(exchange, 400, "Valid product ID required");
                return;
            }

            adjustProductStock(id, delta);
            sendText(exchange, 200, "Stock updated successfully");
        } catch (SecurityException e) {
            sendText(exchange, 403, e.getMessage());
        } catch (Exception e) {
            sendText(exchange, 500, "Unable to adjust stock: " + e.getMessage());
        }
    }

    private static void handleAdminOrders(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }

        Map<String, String> form = parseForm(exchange);
        try {
            requireAdmin(exchange, form);
            List<String> orders = fetchAllOrders();
            sendText(exchange, 200, "[" + String.join(",", orders) + "]", "application/json");
        } catch (SecurityException e) {
            sendText(exchange, 403, e.getMessage());
        } catch (Exception e) {
            sendText(exchange, 500, "Unable to fetch orders: " + e.getMessage());
        }
    }

    private static void handleAdminOrderStatus(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }

        Map<String, String> form = parseForm(exchange);
        try {
            requireAdmin(exchange, form);
            int orderId = Integer.parseInt(form.getOrDefault("order_id", "0"));
            String status = form.getOrDefault("status", "").trim().toUpperCase();

            if (orderId <= 0 || status.isBlank()) {
                sendText(exchange, 400, "Order ID and status are required");
                return;
            }

            updateOrderStatus(orderId, status);
            sendText(exchange, 200, "Order status updated to " + status);
        } catch (SecurityException e) {
            sendText(exchange, 403, e.getMessage());
        } catch (Exception e) {
            sendText(exchange, 500, "Unable to update order status: " + e.getMessage());
        }
    }

    private static void handleAdminUsers(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }

        Map<String, String> form = parseForm(exchange);
        try {
            requireAdmin(exchange, form);
            if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendText(exchange, 200, fetchUsers(), "application/json");
                return;
            }
            if ("DELETE".equalsIgnoreCase(exchange.getRequestMethod()) || "POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                int userId = Integer.parseInt(form.getOrDefault("user_id", "0"));
                if (userId <= 0 || !deleteUser(userId)) {
                    sendText(exchange, 404, "User not found");
                    return;
                }
                sendText(exchange, 200, "User deleted successfully");
                return;
            }
            sendText(exchange, 405, "Method not allowed");
        } catch (SecurityException e) {
            sendText(exchange, 403, e.getMessage());
        } catch (Exception e) {
            sendText(exchange, 500, "Unable to manage users: " + e.getMessage());
        }
    }

    private static void handleAdminAnalytics(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
            return;
        }

        Map<String, String> form = parseForm(exchange);
        try {
            requireAdmin(exchange, form);
            String analyticsJson = fetchAnalytics();
            sendText(exchange, 200, analyticsJson, "application/json");
        } catch (SecurityException e) {
            sendText(exchange, 403, e.getMessage());
        } catch (Exception e) {
            sendText(exchange, 500, "Unable to compute analytics: " + e.getMessage());
        }
    }

    private static UserAccount getAuthenticatedUser(HttpExchange exchange, Map<String, String> form) {
        String token = form.getOrDefault("token", "");
        if (token.isBlank()) {
            String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                token = authHeader.substring(7).trim();
            }
        }
        if (!token.isBlank()) {
            return SESSIONS.get(token);
        }
        return null;
    }

    private static void requireAdmin(HttpExchange exchange, Map<String, String> form) throws Exception {
        UserAccount user = getAuthenticatedUser(exchange, form);
        if (user != null && "ADMIN".equalsIgnoreCase(user.role)) {
            return;
        }

        // Backward compatibility fallback using credentials in form
        String email = form.getOrDefault("admin_email", "");
        String password = form.getOrDefault("admin_password", "");
        if (!email.isBlank() && !password.isBlank()) {
            UserAccount legacy = loginUser(email, password);
            if (legacy != null && "ADMIN".equalsIgnoreCase(legacy.role)) {
                return;
            }
        }

        throw new SecurityException("Administrator access required");
    }

    private static void ensureDatabaseSchema() throws Exception {
        try (Connection connection = DBConnection.getConnection();
             Statement statement = connection.createStatement()) {

            // Migration 0: Users password column expansion for PBKDF2 hashes
            try {
                statement.executeUpdate("ALTER TABLE users MODIFY COLUMN password VARCHAR(255)");
            } catch (SQLException ignored) {}

            // Migration 1: Users role column
            try {
                statement.executeUpdate("ALTER TABLE users ADD COLUMN role VARCHAR(20) NOT NULL DEFAULT 'USER'");
            } catch (SQLException ignored) {}

            // Migration 1.5: Users contact_number column
            try {
                statement.executeUpdate("ALTER TABLE users ADD COLUMN contact_number VARCHAR(20) DEFAULT ''");
            } catch (SQLException ignored) {}

            // Migration 2: Products stock column
            try {
                statement.executeUpdate("ALTER TABLE products ADD COLUMN stock INT NOT NULL DEFAULT 15");
            } catch (SQLException ignored) {}

            // Migration 3: Orders total_price & status columns
            try {
                statement.executeUpdate("ALTER TABLE orders ADD COLUMN total_price DECIMAL(10,2) NOT NULL DEFAULT 0.00");
            } catch (SQLException ignored) {}
            try {
                statement.executeUpdate("ALTER TABLE orders ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'PENDING'");
            } catch (SQLException ignored) {}

            String adminPassword = System.getenv("ADMIN_PASSWORD");
            if (adminPassword == null || adminPassword.isBlank()) {
                System.err.println("ADMIN_PASSWORD is unset; skipping administrator account creation.");
            } else {
                try (PreparedStatement checkAdmin = connection.prepareStatement("SELECT password FROM users WHERE email = ?")) {
                    checkAdmin.setString(1, "admin@inventory.com");
                    try (ResultSet rs = checkAdmin.executeQuery()) {
                        if (!rs.next()) {
                            String hashed = hashPassword(adminPassword);
                            try (PreparedStatement insertAdmin = connection.prepareStatement(
                                    "INSERT INTO users (name, email, password, role) VALUES (?, ?, ?, ?)")) {
                                insertAdmin.setString(1, "Store Administrator");
                                insertAdmin.setString(2, "admin@inventory.com");
                                insertAdmin.setString(3, hashed);
                                insertAdmin.setString(4, "ADMIN");
                                insertAdmin.executeUpdate();
                            }
                        } else {
                            statement.executeUpdate("UPDATE users SET role = 'ADMIN' WHERE email = 'admin@inventory.com'");
                        }
                    }
                }
            }

            // Sync stock and images for existing products if stock is missing or 0
            statement.executeUpdate("UPDATE products SET stock = 15 WHERE stock IS NULL OR stock = 0");
            statement.executeUpdate("UPDATE products SET stock = 0 WHERE id = 14"); // Wall clock out-of-stock demo
            statement.executeUpdate("UPDATE products SET stock = 3 WHERE id = 8");  // Smart watch low-stock demo
            statement.executeUpdate("UPDATE products SET stock = 4 WHERE id = 6");  // Garden tools low-stock demo
            statement.executeUpdate("UPDATE products SET stock = 2 WHERE id = 12"); // 4K Monitor low-stock demo
            statement.executeUpdate("UPDATE products SET image = 'http://localhost:8080/images/20.png' WHERE id = 20");
            for (int i = 5; i <= 19; i++) {
                String imgName = String.format("%02d.png", i);
                statement.executeUpdate("UPDATE products SET image = 'http://localhost:8080/images/" + imgName + "' WHERE id = " + i);
            }
        }
    }

    private static List<String> fetchProductsFromDb() throws Exception {
        List<String> products = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT id, name, price, image, category, COALESCE(stock, 0) as stock FROM products ORDER BY id");
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                int id = resultSet.getInt("id");
                String name = resultSet.getString("name");
                double price = resultSet.getDouble("price");
                String image = resultSet.getString("image");
                String category = resultSet.getString("category");
                int stock = resultSet.getInt("stock");

                products.add("{\"id\":" + id + ",\"name\":" + jsonString(name)
                        + ",\"price\":" + price + ",\"image\":" + jsonString(image)
                        + ",\"category\":" + jsonString(category) + ",\"stock\":" + stock + "}");
            }
        }

        if (products.isEmpty()) {
            throw new SQLException("No products found in database");
        }
        return products;
    }

    private static void saveOrderWithStockDeduction(String email, String userName, String shippingAddress, int productId, int quantity) throws Exception {
        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                // 1. Check & deduct stock atomically
                double unitPrice = 0.0;
                try (PreparedStatement checkProduct = connection.prepareStatement("SELECT price, stock, name FROM products WHERE id = ? FOR UPDATE")) {
                    checkProduct.setInt(1, productId);
                    try (ResultSet rs = checkProduct.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalStateException("Product not found");
                        }
                        unitPrice = rs.getDouble("price");
                        int currentStock = rs.getInt("stock");
                        String productName = rs.getString("name");
                        if (currentStock < quantity) {
                            throw new IllegalStateException("Insufficient stock for " + productName + " (Available: " + currentStock + ")");
                        }
                    }
                }

                try (PreparedStatement deductStock = connection.prepareStatement(
                        "UPDATE products SET stock = stock - ? WHERE id = ? AND stock >= ?")) {
                    deductStock.setInt(1, quantity);
                    deductStock.setInt(2, productId);
                    deductStock.setInt(3, quantity);
                    int updated = deductStock.executeUpdate();
                    if (updated == 0) {
                        throw new IllegalStateException("Insufficient stock available for this product");
                    }
                }

                // 2. Insert Order
                double totalPrice = unitPrice * quantity;
                int orderId = 0;
                try (PreparedStatement orderStatement = connection.prepareStatement(
                        "INSERT INTO orders (user_email, product_id, quantity, total_price, status) VALUES (?, ?, ?, ?, ?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    orderStatement.setString(1, email);
                    orderStatement.setInt(2, productId);
                    orderStatement.setInt(3, quantity);
                    orderStatement.setDouble(4, totalPrice);
                    orderStatement.setString(5, "PENDING");
                    orderStatement.executeUpdate();
                    try (ResultSet generatedKeys = orderStatement.getGeneratedKeys()) {
                        if (generatedKeys.next()) {
                            orderId = generatedKeys.getInt(1);
                        }
                    }
                }

                // 3. Insert Shipping
                try (PreparedStatement shippingStatement = connection.prepareStatement(
                        "INSERT INTO shipping (user_name, shipping_address, product_id) VALUES (?, ?, ?)")) {
                    shippingStatement.setString(1, userName);
                    shippingStatement.setString(2, shippingAddress);
                    shippingStatement.setInt(3, productId);
                    shippingStatement.executeUpdate();
                }

                connection.commit();
            } catch (Exception e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    private static List<String> fetchUserOrders(String email) throws Exception {
        List<String> orders = new ArrayList<>();
        String query = "SELECT o.id, o.product_id, p.name as product_name, p.image, p.price, o.quantity, o.total_price, "
                + "o.status, o.order_date, s.shipping_address "
                + "FROM orders o "
                + "LEFT JOIN products p ON o.product_id = p.id "
                + "LEFT JOIN shipping s ON (s.product_id = o.product_id AND s.id = (SELECT MAX(id) FROM shipping WHERE product_id = o.product_id)) "
                + "WHERE o.user_email = ? ORDER BY o.id DESC";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setString(1, email);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    orders.add("{\"id\":" + rs.getInt("id")
                            + ",\"product_id\":" + rs.getInt("product_id")
                            + ",\"product_name\":" + jsonString(rs.getString("product_name"))
                            + ",\"image\":" + jsonString(rs.getString("image"))
                            + ",\"price\":" + rs.getDouble("price")
                            + ",\"quantity\":" + rs.getInt("quantity")
                            + ",\"total_price\":" + rs.getDouble("total_price")
                            + ",\"status\":" + jsonString(rs.getString("status"))
                            + ",\"order_date\":" + jsonString(rs.getString("order_date"))
                            + ",\"shipping_address\":" + jsonString(rs.getString("shipping_address"))
                            + "}");
                }
            }
        }
        return orders;
    }

    private static List<String> fetchAllOrders() throws Exception {
        List<String> orders = new ArrayList<>();
        String query = "SELECT o.id, o.user_email, o.product_id, p.name as product_name, p.price, o.quantity, "
                + "o.total_price, o.status, o.order_date, s.user_name, s.shipping_address "
                + "FROM orders o "
                + "LEFT JOIN products p ON o.product_id = p.id "
                + "LEFT JOIN shipping s ON (s.product_id = o.product_id AND s.id = (SELECT MAX(id) FROM shipping WHERE product_id = o.product_id)) "
                + "ORDER BY o.id DESC";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(query);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                orders.add("{\"id\":" + rs.getInt("id")
                        + ",\"user_email\":" + jsonString(rs.getString("user_email"))
                        + ",\"user_name\":" + jsonString(rs.getString("user_name"))
                        + ",\"product_id\":" + rs.getInt("product_id")
                        + ",\"product_name\":" + jsonString(rs.getString("product_name"))
                        + ",\"price\":" + rs.getDouble("price")
                        + ",\"quantity\":" + rs.getInt("quantity")
                        + ",\"total_price\":" + rs.getDouble("total_price")
                        + ",\"status\":" + jsonString(rs.getString("status"))
                        + ",\"order_date\":" + jsonString(rs.getString("order_date"))
                        + ",\"shipping_address\":" + jsonString(rs.getString("shipping_address"))
                        + "}");
            }
        }
        return orders;
    }

    private static void updateOrderStatus(int orderId, String status) throws Exception {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("UPDATE orders SET status = ? WHERE id = ?")) {
            statement.setString(1, status);
            statement.setInt(2, orderId);
            statement.executeUpdate();
        }
    }

    private static void addProduct(String name, double price, String image, String category, int stock) throws Exception {
        try (Connection connection = DBConnection.getConnection()) {
            int nextId;
            try (PreparedStatement idStatement = connection.prepareStatement("SELECT COALESCE(MAX(id), 0) + 1 FROM products");
                 ResultSet resultSet = idStatement.executeQuery()) {
                resultSet.next();
                nextId = resultSet.getInt(1);
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO products (id, name, price, image, category, stock) VALUES (?, ?, ?, ?, ?, ?)")) {
                statement.setInt(1, nextId);
                statement.setString(2, name);
                statement.setDouble(3, price);
                statement.setString(4, image.isBlank() ? "http://localhost:8080/images/20.png" : image);
                statement.setString(5, category);
                statement.setInt(6, stock);
                statement.executeUpdate();
            }
        }
    }

    private static void updateProduct(int id, String name, double price, String image, String category, int stock) throws Exception {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE products SET name = ?, price = ?, image = ?, category = ?, stock = ? WHERE id = ?")) {
            statement.setString(1, name);
            statement.setDouble(2, price);
            statement.setString(3, image);
            statement.setString(4, category);
            statement.setInt(5, stock);
            statement.setInt(6, id);
            statement.executeUpdate();
        }
    }

    private static void deleteProduct(int id) throws Exception {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM products WHERE id = ?")) {
            statement.setInt(1, id);
            statement.executeUpdate();
        }
    }

    private static void adjustProductStock(int id, int delta) throws Exception {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE products SET stock = GREATEST(0, stock + ?) WHERE id = ?")) {
            statement.setInt(1, delta);
            statement.setInt(2, id);
            statement.executeUpdate();
        }
    }

    private static String fetchAnalytics() throws Exception {
        double totalRevenue = 0.0;
        int totalOrders = 0;
        int totalUsers = 0;
        int totalProducts = 0;
        int lowStockCount = 0;
        int outOfStockCount = 0;

        try (Connection connection = DBConnection.getConnection()) {
            try (Statement st = connection.createStatement();
                 ResultSet rs = st.executeQuery("SELECT COALESCE(SUM(total_price), 0), COUNT(*) FROM orders WHERE status <> 'CANCELLED'")) {
                if (rs.next()) {
                    totalRevenue = rs.getDouble(1);
                    totalOrders = rs.getInt(2);
                }
            }

            try (Statement st = connection.createStatement();
                 ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM users WHERE role <> 'ADMIN'")) {
                if (rs.next()) {
                    totalUsers = rs.getInt(1);
                }
            }

            try (Statement st = connection.createStatement();
                 ResultSet rs = st.executeQuery("SELECT COUNT(*), "
                         + "SUM(CASE WHEN stock <= 5 AND stock > 0 THEN 1 ELSE 0 END), "
                         + "SUM(CASE WHEN stock = 0 THEN 1 ELSE 0 END) FROM products")) {
                if (rs.next()) {
                    totalProducts = rs.getInt(1);
                    lowStockCount = rs.getInt(2);
                    outOfStockCount = rs.getInt(3);
                }
            }
        }

        return "{\"totalRevenue\":" + totalRevenue
                + ",\"totalOrders\":" + totalOrders
                + ",\"totalUsers\":" + totalUsers
                + ",\"totalProducts\":" + totalProducts
                + ",\"lowStockCount\":" + lowStockCount
                + ",\"outOfStockCount\":" + outOfStockCount
                + "}";
    }

    private static String fetchUsers() throws Exception {
        List<String> users = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT id, name, email, role, COALESCE(contact_number, '') as contact_number FROM users ORDER BY id");
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                users.add("{\"id\":" + resultSet.getInt("id") + ",\"name\":"
                        + jsonString(resultSet.getString("name")) + ",\"email\":"
                        + jsonString(resultSet.getString("email")) + ",\"role\":"
                        + jsonString(resultSet.getString("role")) + ",\"contact_number\":"
                        + jsonString(resultSet.getString("contact_number")) + "}");
            }
        }
        return "[" + String.join(",", users) + "]";
    }

    private static boolean deleteUser(int userId) throws Exception {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM users WHERE id = ? AND role <> 'ADMIN'")) {
            statement.setInt(1, userId);
            return statement.executeUpdate() > 0;
        }
    }

    private static boolean registerUser(String name, String email, String password, String contactNumber) throws Exception {
        try (Connection connection = DBConnection.getConnection()) {
            try (PreparedStatement check = connection.prepareStatement("SELECT id FROM users WHERE email = ?")) {
                check.setString(1, email);
                try (ResultSet rs = check.executeQuery()) {
                    if (rs.next()) return false;
                }
            }

            String hashed = hashPassword(password);
            try (PreparedStatement insert = connection.prepareStatement(
                    "INSERT INTO users (name, email, password, role, contact_number) VALUES (?, ?, ?, 'USER', ?)")) {
                insert.setString(1, name);
                insert.setString(2, email);
                insert.setString(3, hashed);
                insert.setString(4, contactNumber == null ? "" : contactNumber);
                insert.executeUpdate();
                return true;
            }
        }
    }

    private static UserAccount loginUser(String email, String password) throws Exception {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT id, name, email, password, role, COALESCE(contact_number, '') as contact_number FROM users WHERE email = ?")) {
            statement.setString(1, email);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return null;
                }
                int id = resultSet.getInt("id");
                String name = resultSet.getString("name");
                String userEmail = resultSet.getString("email");
                String storedPassword = resultSet.getString("password");
                String role = resultSet.getString("role");
                String contactNumber = resultSet.getString("contact_number");

                if (verifyPassword(password, storedPassword)) {
                    // Upgrade legacy plaintext password to PBKDF2 hash on successful login
                    if (!storedPassword.startsWith("PBKDF2$")) {
                        try (PreparedStatement upgrade = connection.prepareStatement("UPDATE users SET password = ? WHERE id = ?")) {
                            upgrade.setString(1, hashPassword(password));
                            upgrade.setInt(2, id);
                            upgrade.executeUpdate();
                        }
                    }
                    return new UserAccount(name, userEmail, role, contactNumber);
                }
            }
        }
        return null;
    }

    private static String hashPassword(String password) {
        try {
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 10000, 256);
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            byte[] hash = skf.generateSecret(spec).getEncoded();
            return "PBKDF2$10000$" + bytesToHex(salt) + "$" + bytesToHex(hash);
        } catch (Exception e) {
            return password;
        }
    }

    private static boolean verifyPassword(String password, String storedHash) {
        if (storedHash == null || password == null) return false;
        if (!storedHash.startsWith("PBKDF2$")) {
            return password.equals(storedHash);
        }
        try {
            String[] parts = storedHash.split("\\$");
            if (parts.length != 4) return false;
            int iterations = Integer.parseInt(parts[1]);
            byte[] salt = hexToBytes(parts[2]);
            byte[] expectedHash = hexToBytes(parts[3]);
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, expectedHash.length * 8);
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            byte[] hash = skf.generateSecret(spec).getEncoded();
            return MessageDigest.isEqual(hash, expectedHash);
        } catch (Exception e) {
            return false;
        }
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    private static byte[] hexToBytes(String hex) {
        int len = hex.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4)
                    + Character.digit(hex.charAt(i + 1), 16));
        }
        return data;
    }

    private static class UserAccount {
        private final String name;
        private final String email;
        private final String role;
        private final String contactNumber;

        private UserAccount(String name, String email, String role, String contactNumber) {
            this.name = name;
            this.email = email;
            this.role = role;
            this.contactNumber = contactNumber == null ? "" : contactNumber;
        }
    }

    private static Map<String, String> parseForm(HttpExchange exchange) throws IOException {
        Map<String, String> result = new HashMap<>();
        String query = exchange.getRequestURI().getRawQuery();
        if (query != null && !query.isBlank()) {
            parsePairs(query, result);
        }
        String raw = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        if (raw == null || raw.isBlank()) {
            return result;
        }
        parsePairs(raw, result);
        return result;
    }

    private static void parsePairs(String raw, Map<String, String> result) {
        String[] pairs = raw.split("&");
        for (String pair : pairs) {
            String[] keyValue = pair.split("=", 2);
            if (keyValue.length != 2) continue;
            String key = URLDecoder.decode(keyValue[0], StandardCharsets.UTF_8);
            String value = URLDecoder.decode(keyValue[1], StandardCharsets.UTF_8);
            result.put(key, value);
        }
    }

    private static void addCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization, X-Requested-With");
    }

    private static void sendText(HttpExchange exchange, int statusCode, String response) throws IOException {
        sendText(exchange, statusCode, response, "text/plain; charset=UTF-8");
    }

    private static void sendText(HttpExchange exchange, int statusCode, String response, String contentType) throws IOException {
        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String jsonString(String value) {
        if (value == null) return "\"\"";
        String escaped = value.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
        return "\"" + escaped + "\"";
    }
}
