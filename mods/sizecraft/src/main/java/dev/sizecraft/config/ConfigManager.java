package dev.sizecraft.config;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
public final class ConfigManager {
    private static Values values = new Values();
    public static class Values {
        public float minScale = 0.03125F, maxScale = 16.0F, baseSpeed = 0.1F, speedExponent = 1.0F, maxSpeedFactor = 4.0F, jumpExponent = 0.5F, stepFactor = 0.6F, maxStep = 4.0F, maxHealth = 20.0F, attackDamageExponent = 0.5F, maxAttackMultiplier = 4.0F, climbFactor = 0.35F, climbMin = 0.06F, climbMax = 0.3F, stepDamageBase = 1.5F, stepDamageMax = 10.0F, propClearRadius = 24.0F;
        public int stepDamageCooldownMs = 750, consentDefaultMask = 65, sessionShortMinutes = 5, sessionMediumMinutes = 15, sessionLongMinutes = 30;
        public Boolean autoClimbDefault = true;
    }
    private ConfigManager() {}
    public static Values get() { return values; }
    public static void load() { Path path = FabricLoader.getInstance().getConfigDir().resolve("sizecraft-common.json"); values = loadFrom(path); System.out.println("SizeCraft config loaded: " + path); }
    public static Values loadFrom(Path path) {
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        try { Files.createDirectories(path.getParent()); if (!Files.exists(path)) { Values defaults = new Values(); Files.writeString(path, gson.toJson(defaults)); return defaults; } Values loaded = gson.fromJson(Files.readString(path), Values.class); if (loaded == null) loaded = new Values(); return normalize(loaded); }
        catch (Exception error) { System.err.println("SizeCraft config error, using defaults: " + error.getMessage()); return new Values(); }
    }
    public static void saveTo(Path path, Values value) throws IOException { Gson gson = new GsonBuilder().setPrettyPrinting().create(); if (path.getParent() != null) Files.createDirectories(path.getParent()); Files.writeString(path, gson.toJson(value)); }
    private static Values normalize(Values v) {
        if (v.minScale < 0.005F) v.minScale = 0.03125F; if (v.maxScale < v.minScale) v.maxScale = 16.0F; if (v.baseSpeed <= 0) v.baseSpeed = 0.1F; if (v.speedExponent <= 0) v.speedExponent = 1.0F; if (v.maxSpeedFactor <= 0) v.maxSpeedFactor = 4.0F; if (v.jumpExponent <= 0) v.jumpExponent = 0.5F; if (v.stepFactor <= 0) v.stepFactor = 0.6F; if (v.maxStep <= 0) v.maxStep = 4.0F; if (v.maxHealth <= 0) v.maxHealth = 20.0F; if (v.attackDamageExponent <= 0) v.attackDamageExponent = 0.5F; if (v.maxAttackMultiplier <= 0) v.maxAttackMultiplier = 4.0F; if (v.climbFactor <= 0) v.climbFactor = 0.35F; if (v.climbMin <= 0) v.climbMin = 0.06F; if (v.climbMax < v.climbMin) v.climbMax = 0.3F; if (v.stepDamageBase <= 0) v.stepDamageBase = 1.5F; if (v.stepDamageMax <= 0) v.stepDamageMax = 10.0F; if (v.stepDamageCooldownMs < 100) v.stepDamageCooldownMs = 750; if (v.autoClimbDefault == null) v.autoClimbDefault = true; if (v.propClearRadius <= 0) v.propClearRadius = 24.0F; if (v.sessionShortMinutes <= 0) v.sessionShortMinutes = 5; if (v.sessionMediumMinutes <= 0) v.sessionMediumMinutes = 15; if (v.sessionLongMinutes <= 0) v.sessionLongMinutes = 30; return v;
    }
}
