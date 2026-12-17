package dev.rylex.questaddons.mixin;

import de.marhali.json5.Json5Element;
import dev.ftb.mods.ftbquests.quest.BaseQuestFile;
import dev.rylex.questaddons.data.EnchantmentOrder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = BaseQuestFile.class, remap = false)
public abstract class BaseQuestFileEnchantmentOrderMixin {
    @ModifyArg(
            method = {"writeDataFull", "writeChapterJsonFiles", "writeRewardTableFiles", "writeChapterGroupsFile"},
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/ftb/mods/ftblibrary/json5/Json5Util;save(Ljava/nio/file/Path;Lde/marhali/json5/Json5Element;)V"),
            index = 1,
            require = 4)
    private Json5Element questaddons$sortEnchantments(Json5Element json) {
        EnchantmentOrder.sort(json);
        return json;
    }
}
