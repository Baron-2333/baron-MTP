package b23.mmp.mixin;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemStackRenderState.class)
public interface ItemStackRenderStateAccessor {
    @Accessor("activeLayerCount") int b23mmp$layerCount();
    @Accessor("displayContext") void b23mmp$setDisplayContext(ItemDisplayContext context);
    @Accessor("animated") void b23mmp$setAnimated(boolean animated);
}