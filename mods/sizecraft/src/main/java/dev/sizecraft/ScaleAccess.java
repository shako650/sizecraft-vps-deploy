package dev.sizecraft;

import net.minecraft.nbt.CompoundTag;

public interface ScaleAccess {
    float sizecraft$getScale();
    void sizecraft$setScale(float scale);
    boolean sizecraft$areInteractionsEnabled();
    void sizecraft$setInteractionsEnabled(boolean enabled);
    int sizecraft$getRank();
    void sizecraft$setRank(int rank);
    boolean sizecraft$isPvpEnabled();
    void sizecraft$setPvpEnabled(boolean enabled);
    boolean sizecraft$isCaptureAllowed();
    void sizecraft$setCaptureAllowed(boolean enabled);
    boolean sizecraft$isAutoClimbEnabled();
    void sizecraft$setAutoClimbEnabled(boolean enabled);
    int sizecraft$getConsentMask();
    void sizecraft$setConsentMask(int mask);
    long sizecraft$getNextChangeAt();
    void sizecraft$setNextChangeAt(long timestamp);
    CompoundTag sizecraft$getPresets();
    void sizecraft$setPresets(CompoundTag presets);
}
