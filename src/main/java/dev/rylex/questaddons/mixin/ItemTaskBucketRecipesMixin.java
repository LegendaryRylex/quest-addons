package dev.rylex.questaddons.mixin;

import de.marhali.json5.Json5Object;
import dev.ftb.mods.ftblibrary.client.config.Tristate;
import dev.ftb.mods.ftbquests.quest.task.ItemTask;
import dev.rylex.questaddons.data.BucketRecipesTask;
import dev.rylex.questaddons.net.ServerChannel;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ItemTask.class, remap = false)
public abstract class ItemTaskBucketRecipesMixin implements BucketRecipesTask {
    @Unique
    private Tristate questaddons$bucketRecipes = Tristate.DEFAULT;

    @Override
    public Tristate questaddons$bucketRecipes() {
        return questaddons$bucketRecipes;
    }

    @Override
    public void questaddons$setBucketRecipes(Tristate value) {
        questaddons$bucketRecipes = value;
    }

    @Inject(method = "writeData", at = @At("TAIL"))
    private void questaddons$writeBucketRecipes(Json5Object json, HolderLookup.Provider provider, CallbackInfo ci) {
        questaddons$bucketRecipes.write(json, KEY);
    }

    @Inject(method = "readData", at = @At("TAIL"))
    private void questaddons$readBucketRecipes(Json5Object json, HolderLookup.Provider provider, CallbackInfo ci) {
        questaddons$bucketRecipes = Tristate.read(json, KEY);
    }

    @Inject(method = "writeNetData", at = @At("TAIL"))
    private void questaddons$writeBucketRecipesNet(RegistryFriendlyByteBuf buf, CallbackInfo ci) {
        questaddons$bucketRecipes.write(buf);
    }

    @Inject(method = "readNetData", at = @At("TAIL"))
    private void questaddons$readBucketRecipesNet(RegistryFriendlyByteBuf buf, CallbackInfo ci) {
        questaddons$bucketRecipes = ServerChannel.serverHasQuestAddons() ? Tristate.read(buf) : Tristate.DEFAULT;
    }
}
