package b23.mmp.mixin;

import b23.mmp.Appearance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.MissingItemModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
    @Shadow @Final protected ItemModelResolver itemModelResolver;

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
    private void b23mmp$populateAvatarHeadItem(LivingEntity entity, LivingEntityRenderState state,
                                               float partialTick, CallbackInfo ci) {
        if (!(state instanceof AvatarRenderState)) return;
        ItemStack helmet = entity.getItemBySlot(EquipmentSlot.HEAD);
        var replacement = Appearance.modelFor(helmet, ItemDisplayContext.HEAD);
        if (replacement != null
                && !(Minecraft.getInstance().getModelManager().getItemModel(replacement) instanceof MissingItemModel)) {
            // Vanilla cleared headItem for armor. Repopulate it for CustomHeadLayer only.
            itemModelResolver.updateForLiving(state.headItem, helmet, ItemDisplayContext.HEAD, entity);
        }
    }
}
