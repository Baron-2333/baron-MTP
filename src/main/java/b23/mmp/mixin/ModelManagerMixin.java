package b23.mmp.mixin;

import b23.mmp.Appearance;
import com.mojang.logging.LogUtils;
import net.minecraft.client.renderer.item.MissingItemModel;
import net.minecraft.client.resources.model.ModelManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelManager.class)
abstract class ModelManagerMixin {
    @Inject(method = "apply", at = @At("TAIL"))
    private void b23mmp$reportBakedAppearances(CallbackInfo ci) {
        ModelManager models = (ModelManager)(Object)this;
        boolean hat = !(models.getItemModel(Appearance.WITCH_HAT) instanceof MissingItemModel);
        boolean knife = !(models.getItemModel(Appearance.IRON_KNIFE) instanceof MissingItemModel);
        if (hat && knife) LogUtils.getLogger().info("[B23-MMP] Baked both appearance models");
        else LogUtils.getLogger().warn("[B23-MMP] Appearance fallback: witch_hat={}, iron_knife={}", hat, knife);
    }
}
