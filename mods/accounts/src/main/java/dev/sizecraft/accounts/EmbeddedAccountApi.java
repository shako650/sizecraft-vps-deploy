package dev.sizecraft.accounts;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
public final class EmbeddedAccountApi {
    private final AccountStore store = AccountStore.get(); private final Gson gson = new Gson(); private final Map<String, long[]> rates = new HashMap<>(); private HttpServer server; private ExecutorService executor;
    public void start() throws IOException { server = HttpServer.create(new InetSocketAddress("0.0.0.0", AccountsConfig.get().apiPort), 0); executor = Executors.newCachedThreadPool(r -> { Thread thread = new Thread(r, "SizeCraft-Accounts-HTTP"); thread.setDaemon(true); return thread; }); server.setExecutor(executor); server.createContext("/", this::handle); server.start(); System.out.println("SizeCraft Accounts module listening on port " + AccountsConfig.get().apiPort); }
    public void stop() { if (server != null) server.stop(0); if (executor != null) executor.shutdownNow(); }
    private void handle(HttpExchange exchange) throws IOException {
        addCors(exchange.getResponseHeaders());
        if (exchange.getRequestMethod().equalsIgnoreCase("OPTIONS")) { exchange.sendResponseHeaders(204, -1); exchange.close(); return; }
        String path = exchange.getRequestURI().getPath(), method = exchange.getRequestMethod().toUpperCase(java.util.Locale.ROOT);
        try {
            byte[] body = readBody(exchange.getRequestBody(), path.equals("/api/launcher/skin") && method.equals("POST") ? 2 * 1024 * 1024 : 64 * 1024);
            if (path.equals("/api/launcher/health") && method.equals("GET")) sendJson(exchange, 200, Map.of("ok", true, "module", "sizecraft-accounts-embedded", "version", "2.0.0"));
            else if (path.equals("/api/launcher/challenge") && method.equals("POST")) { checkRate("challenge:" + ip(exchange), 30); JsonObject json = json(body); String purpose = json.has("purpose") ? json.get("purpose").getAsString() : "login"; sendJson(exchange, 200, store.challenge(requiredString(json, "nickname"), purpose)); }
            else if (path.equals("/api/launcher/register") && method.equals("POST")) { checkRate("register:" + ip(exchange), 5); JsonObject json = json(body); sendJson(exchange, 201, store.register(requiredString(json, "nickname"), requiredString(json, "challenge"), requiredString(json, "ciphertext"))); }
            else if (path.equals("/api/launcher/login") && method.equals("POST")) { JsonObject json = json(body); String nickname = requiredString(json, "nickname"); checkRate("login:" + nickname.toLowerCase(java.util.Locale.ROOT) + ":" + ip(exchange), 8); sendJson(exchange, 200, store.login(nickname, requiredString(json, "challenge"), requiredString(json, "proof"))); }
            else if (path.equals("/api/launcher/logout") && method.equals("POST")) { requireUser(method, path, body, exchange.getRequestHeaders()); store.logout(exchange.getRequestHeaders().getFirst("X-Session-Id")); sendJson(exchange, 200, Map.of("ok", true)); }
            else if (path.equals("/api/launcher/me") && method.equals("GET")) { AccountStore.User user = requireUser(method, path, body, exchange.getRequestHeaders()); sendJson(exchange, 200, Map.of("user", store.profile(user))); }
            else if (path.startsWith("/api/launcher/validate/") && method.equals("GET")) { AccountStore.User user = requireUser(method, path, body, exchange.getRequestHeaders()); if (!user.nickname.equalsIgnoreCase(path.substring("/api/launcher/validate/".length()))) throw new ApiException(403, "nickname_mismatch", "Ник не совпадает с аккаунтом"); sendJson(exchange, 200, Map.of("valid", true, "user", store.profile(user))); }
            else if (path.startsWith("/api/launcher/public-profile/") && method.equals("GET")) { AccountStore.User user = store.findPublicUser(path.substring("/api/launcher/public-profile/".length())); if (user == null) throw new ApiException(404, "not_found", "Аккаунт не найден"); exchange.getResponseHeaders().set("Cache-Control", "public, max-age=20"); sendJson(exchange, 200, Map.of("user", store.profile(user))); }
            else if (path.equals("/api/launcher/model") && method.equals("PUT")) { AccountStore.User user = requireUser(method, path, body, exchange.getRequestHeaders()); store.updateModel(user, requiredString(json(body), "model")); sendJson(exchange, 200, Map.of("user", store.profile(user))); }
            else if (path.equals("/api/launcher/skin") && method.equals("POST")) { AccountStore.User user = requireUser(method, path, body, exchange.getRequestHeaders()); checkRate("skin:" + user.id, 12); store.saveSkin(user, body, exchange.getRequestHeaders().getFirst("X-Skin-Model")); sendJson(exchange, 200, Map.of("user", store.profile(user))); }
            else if (path.equals("/api/launcher/skin") && method.equals("DELETE")) { AccountStore.User user = requireUser(method, path, body, exchange.getRequestHeaders()); store.deleteSkin(user); sendJson(exchange, 200, Map.of("user", store.profile(user))); }
            else if (path.startsWith("/api/launcher/skins/") && method.equals("GET")) { String filename = path.substring("/api/launcher/skins/".length()); if (!filename.endsWith(".png")) throw new ApiException(404, "not_found", "Скин не найден"); byte[] png = store.readSkin(store.findPublicUser(filename.substring(0, filename.length() - 4))); if (png == null) throw new ApiException(404, "not_found", "Скин не найден"); sendPng(exchange, png); }
            else throw new ApiException(404, "not_found", "Не найдено");
        } catch (ApiException error) { sendJson(exchange, error.status, Map.of("error", error.code, "message", error.getMessage())); } catch (Exception error) { System.err.println("SizeCraft Accounts HTTP error: " + error); sendJson(exchange, 500, Map.of("error", "internal", "message", "Внутренняя ошибка аккаунтов")); } finally { exchange.close(); }
    }
    private AccountStore.User requireUser(String method, String path, byte[] body, Headers headers) { long timestamp; try { timestamp = Long.parseLong(headers.getFirst("X-Timestamp")); } catch (Exception error) { throw new ApiException(401, "unauthorized", "Некорректный timestamp"); } AccountStore.User user = store.authenticate(headers.getFirst("X-Session-Id"), timestamp, headers.getFirst("X-Nonce"), headers.getFirst("X-Signature"), method, path, body); if (user == null) throw new ApiException(401, "unauthorized", "Сессия недействительна. Войди снова в лаунчере"); return user; }
    private static byte[] readBody(InputStream input, int max) throws IOException, ApiException { ByteArrayOutputStream output = new ByteArrayOutputStream(); byte[] buffer = new byte[8192]; int read, total = 0; while ((read = input.read(buffer)) != -1) { total += read; if (total > max) throw new ApiException(413, "too_large", "Слишком большой запрос"); output.write(buffer, 0, read); } return output.toByteArray(); }
    private static JsonObject json(byte[] body) { try { return JsonParser.parseString(new String(body, StandardCharsets.UTF_8)).getAsJsonObject(); } catch (Exception error) { throw new ApiException(400, "invalid_json", "Некорректный JSON"); } }
    private static String requiredString(JsonObject json, String key) { if (!json.has(key) || json.get(key).isJsonNull()) throw new ApiException(400, "invalid_input", "Не заполнено поле " + key); return json.get(key).getAsString(); }
    private void sendJson(HttpExchange exchange, int status, Object body) throws IOException { byte[] bytes = gson.toJson(body).getBytes(StandardCharsets.UTF_8); exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8"); exchange.sendResponseHeaders(status, bytes.length); try (OutputStream output = exchange.getResponseBody()) { output.write(bytes); } }
    private void sendPng(HttpExchange exchange, byte[] bytes) throws IOException { exchange.getResponseHeaders().set("Content-Type", "image/png"); exchange.getResponseHeaders().set("Cache-Control", "public, max-age=30"); exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff"); exchange.sendResponseHeaders(200, bytes.length); try (OutputStream output = exchange.getResponseBody()) { output.write(bytes); } }
    private static void addCors(Headers headers) { headers.set("Access-Control-Allow-Origin", "*"); headers.set("Access-Control-Allow-Headers", "Content-Type, X-Session-Id, X-Timestamp, X-Nonce, X-Signature, X-Skin-Model"); headers.set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS"); headers.set("X-Content-Type-Options", "nosniff"); }
    private String ip(HttpExchange exchange) { return exchange.getRemoteAddress() != null && exchange.getRemoteAddress().getAddress() != null ? exchange.getRemoteAddress().getAddress().getHostAddress() : "local"; }
    private synchronized void checkRate(String key, int limit) { long now = System.currentTimeMillis(); if (rates.size() > 10_000) rates.entrySet().removeIf(entry -> now - entry.getValue()[0] > 60_000L); long[] bucket = rates.get(key); if (bucket == null || now - bucket[0] >= 60_000L) { rates.put(key, new long[]{now, 1}); return; } bucket[1] += 1; if (bucket[1] > limit) throw new ApiException(429, "rate_limited", "Слишком много попыток. Подожди минуту"); }
}
