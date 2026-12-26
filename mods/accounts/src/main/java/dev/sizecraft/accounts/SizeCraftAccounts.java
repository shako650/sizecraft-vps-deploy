package dev.sizecraft.accounts;
import net.fabricmc.api.ModInitializer;
public final class SizeCraftAccounts implements ModInitializer {
    private static EmbeddedAccountApi http;
    @Override public void onInitialize() { AccountsConfig.load(); if (net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.SERVER) { AccountStore.get(); try { http = new EmbeddedAccountApi(); http.start(); } catch (Exception error) { throw new RuntimeException("Cannot start embedded SizeCraft Accounts module", error); } Runtime.getRuntime().addShutdownHook(new Thread(() -> { if (http != null) http.stop(); })); ServerAuthManager.initialize(); } System.out.println("SizeCraft Accounts 2.0.0 initialized"); }
}
