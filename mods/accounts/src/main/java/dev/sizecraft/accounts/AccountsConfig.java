package dev.sizecraft.accounts;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;
public final class AccountsConfig {
    public static final class Values {
        public String apiBase = "http://127.0.0.1:25566", autoServer = "";
        public int apiPort = 25566, autoServerPort = 25565;
        public boolean requireAuth = true;
    }
    private static Values values = new Values();
    private AccountsConfig() {}
    public static Values get() { return values; }
    public static void load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("sizecraft-accounts.json"); Gson gson = new GsonBuilder().setPrettyPrinting().create();
        try { Files.createDirectories(path.getParent()); if (!Files.exists(path)) { values = new Values(); Files.writeString(path, gson.toJson(values)); return; } Values loaded = gson.fromJson(Files.readString(path), Values.class); values = loaded == null ? new Values() : loaded; if (values.apiBase == null || !(values.apiBase.startsWith("http://") || values.apiBase.startsWith("https://"))) values.apiBase = "http://127.0.0.1:25566"; values.apiBase = values.apiBase.replaceAll("/+$", ""); if (values.apiPort < 1 || values.apiPort > 65535) values.apiPort = 25566; if (values.autoServerPort < 1 || values.autoServerPort > 65535) values.autoServerPort = 25565; }
        catch (Exception error) { values = new Values(); System.err.println("SizeCraft Accounts config error, using defaults: " + error.getMessage()); }
    }
}
