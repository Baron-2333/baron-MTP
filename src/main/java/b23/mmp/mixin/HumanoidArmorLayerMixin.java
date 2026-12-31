package b23.mmp.mixin;

import b23.mmp.Appearance;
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
abstract class HumanoidArmorLayerMixin {
    @Inject(method = "renderArmorPiece", at = @At("HEAD"), cancellable = true)
    private void b23mmp$hideReplacedHelmet(PoseStack pose, SubmitNodeCollector collector, ItemStack stack,
                                          EquipmentSlot slot, int light, HumanoidRenderState state, CallbackInfo ci) {
        if (slot == EquipmentSlot.HEAD && state instanceof AvatarRenderState && !state.headItem.isEmpty()
                && Appearance.modelFor(stack, ItemDisplayContext.HEAD) != null) ci.cancel();
    }
}
