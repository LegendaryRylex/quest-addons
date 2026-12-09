package dev.rylex.questaddons.data;

import dev.ftb.mods.ftblibrary.client.config.Tristate;

public interface BucketRecipesTask {
    String KEY = "bucket_opens_fluid_recipes";

    Tristate questaddons$bucketRecipes();

    void questaddons$setBucketRecipes(Tristate value);
}
