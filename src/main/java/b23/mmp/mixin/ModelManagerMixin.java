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
        var catalog = Appearance.Material.values();
        int available = 0;
        for (var material : catalog) {
            if (models.getItemModel(material.model) instanceof MissingItemModel) {
                LogUtils.getLogger().warn("[B23-MMP] Missing appearance: {}", material.model);
            } else {
                available++;
            }
        }
        LogUtils.getLogger().info("[B23-MMP] Baked {} / {} appearance models", available, catalog.length);
    }
}
