package dev.rylex.questaddons.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class PackConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec.BooleanValue BUCKET_OPENS_FLUID_RECIPES = BUILDER.comment(
                    "Whether clicking a bucket in an item task, item line or recipe link opens the recipes that make its fluid instead of the bucket's.",
                    "Item tasks can override this with their own Bucket Opens Fluid Recipes setting.")
            .define("bucket_opens_fluid_recipes", true);
    public static final ModConfigSpec.BooleanValue CLIENT_ONLY = BUILDER.comment(
                    "Dev tool: act as if the server does not have the mod, as happens on its own when joining a server without it.",
                    "Turned off: the Throughput task, which cannot be added, and the per-task Bucket Opens Fluid Recipes setting, which is hidden while the pack-wide one still applies.",
                    "Give Smart Filter puts the filter in your inventory in creative, runs /give if you are an op, and otherwise copies the filter text. It needs FTB Filter System on the server.")
            .define("client_only", false);
    public static final ModConfigSpec SPEC = BUILDER.build();

    private PackConfig() {}
}
