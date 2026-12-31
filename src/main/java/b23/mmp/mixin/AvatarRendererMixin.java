package b23.mmp.mixin;

import b23.mmp.client.ReplacementModels;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
    private void b23mmp$populateAvatarHeadItem(Avatar entity, AvatarRenderState state, float partialTick, CallbackInfo ci) {
        ItemStack helmet = state.headEquipment;
        if (!HumanoidArmorLayer.shouldRender(helmet, EquipmentSlot.HEAD)) return;
        var client = Minecraft.getInstance();
        // Vanilla already cleared headItem for fitted armor. Suppress that armor only after populating CustomHeadLayer.
        if (ReplacementModels.appendForLiving(state.headItem, helmet, ItemDisplayContext.HEAD, entity,
                client.getItemModelResolver(), client.getModelManager())) {
            state.headEquipment = ItemStack.EMPTY;
        }
    }
}
