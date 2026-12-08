package dev.rylex.questaddons.compat.ftbxmodcompat;

import net.neoforged.fml.ModList;

public final class XModCompat {
    public static final String MOD_ID = "ftbxmodcompat";

    private XModCompat() {}

    public static boolean isLoaded() {
        return ModList.get().isLoaded(MOD_ID);
    }
}
