package com.searchengine;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.Executors;

public class App {
    private static final QueryEngine engine = QueryEngine.getInstance();

    public static void start(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.setExecutor(Executors.newFixedThreadPool(4));

        server.createContext("/api/search", App::handleSearch);
        server.createContext("/api/suggest", App::handleSuggest);
        server.createContext("/api/stats", App::handleStats);

        Path uiPath = Paths.get("ui");
        if (Files.isDirectory(uiPath)) {
            server.createContext("/", exchange -> serveStatic(exchange, uiPath));
        }

        server.start();
        System.out.println("G00gl3yyy server running on http://localhost:" + port);
    }

    private static void handleSearch(HttpExchange exchange) throws IOException {
        Map<String, String> params = parseQuery(exchange.getRequestURI().getQuery());
        String query = params.getOrDefault("q", "");
        int page = parseInt(params.getOrDefault("page", "1"));
        int limit = parseInt(params.getOrDefault("limit", "10"));

        if (query.trim().isEmpty()) {
            sendJson(exchange, 200, "{\"results\":[],\"total\":0,\"searchTime\":0,\"query\":\"\"}");
            return;
        }

        Map<String, Object> result = engine.search(query, page, limit);
        sendJson(exchange, 200, toJson(result));
    }

    private static void handleSuggest(HttpExchange exchange) throws IOException {
        Map<String, String> params = parseQuery(exchange.getRequestURI().getQuery());
        String partial = params.getOrDefault("q", "");

        if (partial.trim().isEmpty()) {
            sendJson(exchange, 200, "{\"suggestions\":[]}");
            return;
        }

        List<String> suggestions = engine.suggest(partial);
        StringBuilder json = new StringBuilder("{\"suggestions\":[");
        for (int i = 0; i < suggestions.size(); i++) {
            json.append("\"").append(escape(suggestions.get(i))).append("\"");
            if (i < suggestions.size() - 1) json.append(",");
        }
        json.append("]}");
        sendJson(exchange, 200, json.toString());
    }

    private static void handleStats(HttpExchange exchange) throws IOException {
        Map<String, Object> stats = engine.getStats();
        sendJson(exchange, 200, toJson(stats));
    }

    @SuppressWarnings("unchecked")
    private static String toJson(Map<String, Object> map) {
        StringBuilder json = new StringBuilder("{");
        int i = 0;
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            if (i++ > 0) json.append(",");
            json.append("\"").append(escape(entry.getKey())).append("\":");
            Object val = entry.getValue();
            if (val instanceof String) {
                json.append("\"").append(escape((String) val)).append("\"");
            } else if (val instanceof Number) {
                json.append(val.toString());
            } else if (val instanceof Boolean) {
                json.append(val.toString());
            } else if (val instanceof List) {
                json.append(toJsonArray((List<Object>) val));
            } else if (val instanceof Map) {
                json.append(toJson((Map<String, Object>) val));
            } else {
                json.append("\"").append(escape(String.valueOf(val))).append("\"");
            }
        }
        json.append("}");
        return json.toString();
    }

    private static String toJsonArray(List<Object> list) {
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) json.append(",");
            Object val = list.get(i);
            if (val instanceof String) {
                json.append("\"").append(escape((String) val)).append("\"");
            } else if (val instanceof Map) {
                json.append(toJson((Map<String, Object>) val));
            } else if (val instanceof Number || val instanceof Boolean) {
                json.append(val.toString());
            } else {
                json.append("\"").append(escape(String.valueOf(val))).append("\"");
            }
        }
        json.append("]");
        return json.toString();
    }

    private static void serveStatic(HttpExchange exchange, Path uiPath) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if (path.equals("/")) path = "/index.html";
        Path file = uiPath.resolve(path.startsWith("/") ? path.substring(1) : path);
        if (Files.exists(file) && !Files.isDirectory(file)) {
            byte[] bytes = Files.readAllBytes(file);
            String contentType = getContentType(file.toString());
            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
        } else {
            Path fallback = uiPath.resolve("index.html");
            if (Files.exists(fallback)) {
                byte[] bytes = Files.readAllBytes(fallback);
                exchange.getResponseHeaders().set("Content-Type", "text/html");
                exchange.sendResponseHeaders(200, bytes.length);
                exchange.getResponseBody().write(bytes);
            } else {
                sendJson(exchange, 404, "{\"error\":\"Not found\"}");
            }
        }
        exchange.close();
    }

    private static void sendJson(HttpExchange exchange, int code, String json) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(code, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private static Map<String, String> parseQuery(String query) {
        Map<String, String> params = new HashMap<>();
        if (query == null) return params;
        for (String pair : query.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2) {
                try {
                    params.put(kv[0], URLDecoder.decode(kv[1], "UTF-8"));
                } catch (Exception ignored) {}
            }
        }
        return params;
    }

    private static int parseInt(String s) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return 1; }
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    private static String getContentType(String name) {
        if (name.endsWith(".html")) return "text/html; charset=utf-8";
        if (name.endsWith(".css")) return "text/css; charset=utf-8";
        if (name.endsWith(".js")) return "application/javascript; charset=utf-8";
        if (name.endsWith(".json")) return "application/json";
        if (name.endsWith(".png")) return "image/png";
        if (name.endsWith(".jpg") || name.endsWith(".jpeg")) return "image/jpeg";
        if (name.endsWith(".svg")) return "image/svg+xml";
        if (name.endsWith(".ico")) return "image/x-icon";
        return "application/octet-stream";
    }
}
