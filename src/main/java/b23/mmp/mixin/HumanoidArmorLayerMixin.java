package b23.mmp.mixin;

import b23.mmp.Appearance;
import b23.mmp.client.artifacts.ArtifactWearables;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidArmorLayer.class)
abstract class HumanoidArmorLayerMixin extends RenderLayer<HumanoidRenderState, HumanoidModel<HumanoidRenderState>> {
    protected HumanoidArmorLayerMixin(RenderLayerParent<HumanoidRenderState, HumanoidModel<HumanoidRenderState>> parent) {
        super(parent);
    }

    @Inject(method = "renderArmorPiece", at = @At("HEAD"), cancellable = true)
    private void b23mmp$hideReplacedHelmet(PoseStack pose, SubmitNodeCollector collector, ItemStack stack,
                                          EquipmentSlot slot, int light, HumanoidRenderState state, CallbackInfo ci) {
        if (!(state instanceof AvatarRenderState avatar) || avatar.isSpectator) return;
        var wearable = ArtifactWearables.match(stack, slot);
        if (wearable != null && ArtifactWearables.submit(wearable, getParentModel(), state, pose, collector, light)) {
            ci.cancel();
            return;
        }
        if (slot == EquipmentSlot.HEAD && !state.headItem.isEmpty()
                && Appearance.modelFor(stack, ItemDisplayContext.HEAD) != null) ci.cancel();
    }
}
