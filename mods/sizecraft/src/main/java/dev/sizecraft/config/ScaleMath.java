package dev.sizecraft.config;
public final class ScaleMath {
    private ScaleMath() {}
    public static float speedFactor(float scale, ConfigManager.Values config) { return clamp((float) Math.pow(scale, config.speedExponent), 0.005F, config.maxSpeedFactor); }
    public static float jumpFactor(float scale, ConfigManager.Values config) { return clamp((float) Math.pow(scale, config.jumpExponent), 0.05F, 4.0F); }
    public static float stepHeight(float scale, ConfigManager.Values config) { if (scale < 1.0F) return Math.max(0.03F, config.stepFactor * scale); return Math.min(config.maxStep, config.stepFactor * (float) Math.sqrt(scale)); }
    public static float attackDamage(float scale, ConfigManager.Values config) { return (float) Math.pow(scale, config.attackDamageExponent); }
    public static float stepDamage(float targetScale, float attackerScale, ConfigManager.Values config) { return clamp(config.stepDamageBase * (attackerScale / targetScale), 1.0F, config.stepDamageMax); }
    public static float walkAnimationTarget(float distance, float scale) { if (distance <= 0.0001F) return 0.0F; float relativeDistance = distance * 4.0F / Math.max(0.005F, scale); return Math.max(0.18F, Math.min(relativeDistance, 1.0F)); }
    public static int toggleMask(int mask, int bit) { return bit >= 0 && bit < 32 ? mask ^ (1 << bit) : mask; }
    private static float clamp(float value, float min, float max) { return Math.max(min, Math.min(max, value)); }
}
