package dev.sizecraft.accounts;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
public final class AccountStore {
    public static final int ITERATIONS = 60_000;
    public static final class User {
        public String id, nickname, nicknameLower, passwordKey, salt, skinModel = "default";
        public int skinVersion; public boolean skinEnabled; public long createdAt;
    }
    private static final class Challenge {
        final String id, nickname, salt; final long expiresAt;
        Challenge(String id, String nickname, String salt) { this.id = id; this.nickname = nickname; this.salt = salt; this.expiresAt = System.currentTimeMillis() + 120_000L; }
    }
    private static final class Session {
        final String userId, secret; final long expiresAt;
        Session(String userId, String secret) { this.userId = userId; this.secret = secret; this.expiresAt = System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000; }
    }
    private static AccountStore instance;
    private final Path root, usersFile, skinDir; private final Gson gson = new GsonBuilder().setPrettyPrinting().create(); private final List<User> users = new ArrayList<>(); private final Map<String, Challenge> challenges = new HashMap<>(); private final Map<String, Session> sessions = new HashMap<>(); private final Map<String, Long> usedNonces = new HashMap<>(); private final KeyPair rsaKeyPair = CryptoSupport.generateRsaKeyPair();
    private AccountStore() {
        root = resolveDataDir(); usersFile = root.resolve("accounts.json"); skinDir = root.resolve("skins");
        try { Files.createDirectories(skinDir); load(); } catch (Exception error) { throw new IllegalStateException("Cannot initialize account storage", error); }
    }
    public static synchronized AccountStore get() { if (instance == null) instance = new AccountStore(); return instance; }
    private static Path resolveDataDir() {
        Path gameDir = FabricLoader.getInstance().getGameDir(); String levelName = "world"; Path properties = gameDir.resolve("server.properties");
        try { if (Files.exists(properties)) for (String line : Files.readAllLines(properties, StandardCharsets.UTF_8)) if (line.startsWith("level-name=")) levelName = line.substring("level-name=".length()).trim(); } catch (Exception ignored) {}
        return gameDir.resolve(levelName).resolve("sizecraft-accounts");
    }
    private static String normalize(String nickname) { return nickname.toLowerCase(java.util.Locale.ROOT); }
    private User findUser(String nickname) { String normalized = normalize(nickname); for (User user : users) if (user.nicknameLower.equals(normalized)) return user; return null; }
    private User findUserById(String id) { for (User user : users) if (user.id.equals(id)) return user; return null; }
    public synchronized Map<String, Object> challenge(String nickname, String purpose) {
        validateNickname(nickname); User user = findUser(nickname); if ("register".equals(purpose) && user != null) throw new ApiException(409, "nickname_taken", "Этот ник уже зарегистрирован");
        String salt = user != null ? user.salt : Base64.getEncoder().encodeToString(CryptoSupport.randomBytes(16)), id = CryptoSupport.token(24);
        challenges.put(id, new Challenge(id, nickname, salt)); cleanupChallenges();
        Map<String, Object> result = new LinkedHashMap<>(); result.put("challenge", id); result.put("salt", salt); result.put("iterations", ITERATIONS); result.put("publicKey", CryptoSupport.publicKeyBase64(rsaKeyPair.getPublic())); return result;
    }
    private Challenge consumeChallenge(String id) { Challenge challenge = id == null ? null : challenges.remove(id); if (challenge == null || challenge.expiresAt < System.currentTimeMillis()) throw new ApiException(401, "invalid_credentials", "Неверный ник, пароль или истёкший запрос"); return challenge; }
    public synchronized Map<String, Object> register(String nickname, String challengeId, String ciphertext) {
        validateNickname(nickname); Challenge challenge = consumeChallenge(challengeId); if (!normalize(challenge.nickname).equals(normalize(nickname))) throw new ApiException(400, "nickname_mismatch", "Ник изменился во время запроса"); if (findUser(nickname) != null) throw new ApiException(409, "nickname_taken", "Этот ник уже зарегистрирован");
        byte[] derived; try { derived = CryptoSupport.decryptBytes(rsaKeyPair.getPrivate(), ciphertext); } catch (Exception error) { throw new ApiException(400, "invalid_crypto", "Не удалось прочитать защищённый пароль"); } if (derived.length != 64) throw new ApiException(400, "invalid_crypto", "Некорректный ключ пароля");
        User user = new User(); user.id = java.util.UUID.randomUUID().toString(); user.nickname = nickname; user.nicknameLower = normalize(nickname); user.passwordKey = Base64.getEncoder().encodeToString(derived); user.salt = challenge.salt; user.createdAt = System.currentTimeMillis(); users.add(user); saveUsers(); return createSession(user);
    }
    public synchronized Map<String, Object> login(String nickname, String challengeId, String proof) {
        Challenge challenge = consumeChallenge(challengeId); User user = findUser(nickname); boolean valid = user != null && user.nicknameLower.equals(challenge.nickname.toLowerCase(java.util.Locale.ROOT)) && proof != null;
        if (valid) { byte[] key = Base64.getDecoder().decode(user.passwordKey); String expected = Base64.getEncoder().encodeToString(CryptoSupport.hmac(key, challenge.id.getBytes(StandardCharsets.UTF_8))); valid = CryptoSupport.equal(expected, proof); }
        if (!valid) throw new ApiException(401, "invalid_credentials", "Неверный ник или пароль"); return createSession(user);
    }
    private Map<String, Object> createSession(User user) { String id = CryptoSupport.token(24), secret = CryptoSupport.token(32); sessions.put(id, new Session(user.id, secret)); cleanupSessions(); Map<String, Object> result = new LinkedHashMap<>(); result.put("sessionId", id); result.put("sessionSecret", secret); result.put("user", profile(user)); return result; }
    public synchronized void logout(String sessionId) { if (sessionId != null) sessions.remove(sessionId); }
    public synchronized User authenticate(String sessionId, long timestamp, String nonce, String signature, String method, String path, byte[] body) {
        if (sessionId == null || nonce == null || signature == null) return null; if (Math.abs(System.currentTimeMillis() - timestamp) > 120_000L) return null; Session session = sessions.get(sessionId); if (session == null || session.expiresAt < System.currentTimeMillis()) return null;
        String expected = CryptoSupport.sessionSignature(session.secret, method, path, timestamp, nonce, body); if (!CryptoSupport.equal(expected, signature)) return null;
        String nonceKey = sessionId + ":" + nonce; Long usedAt = usedNonces.get(nonceKey); if (usedAt != null && usedAt > System.currentTimeMillis()) return null; usedNonces.put(nonceKey, System.currentTimeMillis() + 180_000L); cleanupNonces(); return findUserById(session.userId);
    }
    public synchronized boolean verifyJoin(String sessionId, String nickname, String proof) { if (sessionId == null || proof == null) return false; Session session = sessions.get(sessionId); if (session == null || session.expiresAt < System.currentTimeMillis()) return false; User user = findUserById(session.userId); if (user == null || !user.nicknameLower.equals(normalize(nickname))) return false; String expected = CryptoSupport.hmacText(session.secret, "sizecraft-join:" + user.nicknameLower); return CryptoSupport.equal(expected, proof); }
    public synchronized User findPublicUser(String nickname) { return findUser(nickname); }
    public Map<String, Object> profile(User user) { Map<String, Object> result = new LinkedHashMap<>(); result.put("nickname", user.nickname); result.put("model", user.skinModel); result.put("skinVersion", user.skinVersion); result.put("skinUrl", user.skinEnabled ? "/api/launcher/skins/" + java.net.URLEncoder.encode(user.nickname, StandardCharsets.UTF_8) + ".png?v=" + user.skinVersion : null); return result; }
    public synchronized User updateModel(User user, String model) { if (!"default".equals(model) && !"slim".equals(model)) throw new ApiException(400, "invalid_model", "Выбери модель Стив или Алекс"); user.skinModel = model; user.skinVersion += 1; saveUsers(); return user; }
    public synchronized User saveSkin(User user, byte[] bytes, String model) { validatePng(bytes); try { Path target = skinDir.resolve(user.id + ".png"), temporary = skinDir.resolve(user.id + ".tmp"); Files.write(temporary, bytes); Files.move(temporary, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING); user.skinEnabled = true; user.skinVersion += 1; if ("default".equals(model) || "slim".equals(model)) user.skinModel = model; saveUsers(); return user; } catch (Exception error) { throw new IllegalStateException("Cannot save skin", error); } }
    public synchronized User deleteSkin(User user) { try { Files.deleteIfExists(skinDir.resolve(user.id + ".png")); } catch (Exception error) { throw new IllegalStateException("Cannot delete skin", error); } user.skinEnabled = false; user.skinVersion += 1; saveUsers(); return user; }
    public synchronized byte[] readSkin(User user) { if (user == null || !user.skinEnabled) return null; try { Path path = skinDir.resolve(user.id + ".png"); return Files.exists(path) ? Files.readAllBytes(path) : null; } catch (Exception error) { return null; } }
    public static void validatePng(byte[] bytes) { if (bytes == null || bytes.length == 0 || bytes.length > 2 * 1024 * 1024) throw new ApiException(413, "too_large", "Скин должен весить не больше 2 МБ"); if (bytes.length < 24 || bytes[0] != (byte) 0x89 || bytes[1] != 'P' || bytes[2] != 'N' || bytes[3] != 'G') throw new ApiException(400, "invalid_skin", "Файл не является PNG"); int width = ((bytes[16] & 0xff) << 24) | ((bytes[17] & 0xff) << 16) | ((bytes[18] & 0xff) << 8) | (bytes[19] & 0xff), height = ((bytes[20] & 0xff) << 24) | ((bytes[21] & 0xff) << 16) | ((bytes[22] & 0xff) << 8) | (bytes[23] & 0xff); if (!(width == 64 && (height == 64 || height == 32))) throw new ApiException(400, "invalid_skin", "Нужен Minecraft-скин 64×64 или 64×32"); }
    private static void validateNickname(String nickname) { if (nickname == null || !nickname.matches("^[A-Za-z0-9_]{3,16}$")) throw new ApiException(400, "invalid_input", "Ник: 3–16 латинских букв, цифр или _"); }
    private void cleanupChallenges() { long now = System.currentTimeMillis(); challenges.entrySet().removeIf(entry -> entry.getValue().expiresAt < now); }
    private void cleanupSessions() { long now = System.currentTimeMillis(); sessions.entrySet().removeIf(entry -> entry.getValue().expiresAt < now); }
    private void cleanupNonces() { if (usedNonces.size() < 10_000) return; long now = System.currentTimeMillis(); usedNonces.entrySet().removeIf(entry -> entry.getValue() < now); }
    private void load() throws Exception { if (!Files.exists(usersFile)) return; JsonObject rootObject = JsonParser.parseString(Files.readString(usersFile, StandardCharsets.UTF_8)).getAsJsonObject(); JsonArray array = rootObject.getAsJsonArray("users"); if (array == null) return; for (var element : array) users.add(gson.fromJson(element, User.class)); }
    private synchronized void saveUsers() { try { Files.createDirectories(root); JsonObject rootObject = new JsonObject(); JsonArray array = new JsonArray(); for (User user : users) array.add(gson.toJsonTree(user)); rootObject.add("users", array); Path temporary = root.resolve("accounts.json.tmp"); Files.writeString(temporary, gson.toJson(rootObject), StandardCharsets.UTF_8); Files.move(temporary, usersFile, java.nio.file.StandardCopyOption.REPLACE_EXISTING); } catch (Exception error) { throw new IllegalStateException("Cannot save account database", error); } }
}
