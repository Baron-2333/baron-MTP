package b23.mmp.mixin;

import b23.mmp.Appearance;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.MissingItemModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemModelResolver.class)
abstract class ItemModelResolverMixin {
    @Shadow @Final private ModelManager modelManager;

    @Inject(method = "appendItemLayers", at = @At("HEAD"), cancellable = true)
    private void b23mmp$useAppearance(ItemStackRenderState state, ItemStack stack, ItemDisplayContext context,
                                      Level level, ItemOwner owner, int seed, CallbackInfo ci) {
        Identifier replacement = Appearance.modelForOwner(stack, context, owner == null ? null : owner.getClass());
        if (replacement == null) return;
        ItemModel model = modelManager.getItemModel(replacement);
        if (model instanceof MissingItemModel) return;
        // Pass the original stack so enchantment foil and other visual data remain intact.
        model.update(state, stack, (ItemModelResolver)(Object)this, context,
                     level instanceof ClientLevel client ? client : null, owner, seed);
        ci.cancel();
    }
}
