package b23.mmp.client;

import b23.mmp.Appearance;
import b23.mmp.mixin.ItemStackRenderStateAccessor;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.MissingItemModel;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A successful render adds layers. This path never renders the vanilla fallback. */
public final class ReplacementModels {
    private ReplacementModels() { }

    public static boolean append(ItemStackRenderState state, ItemStack stack, ItemDisplayContext context, Level level,
                                 ItemOwner owner, int seed, ItemModelResolver resolver, ModelManager manager) {
        var id = Appearance.modelForOwner(stack, context, owner == null ? null : owner.getClass());
        if (id == null) return false;
        var model = manager.getItemModel(id);
        if (model instanceof MissingItemModel) return false;

        var access = (ItemStackRenderStateAccessor)state;
        int layers = access.b23mmp$layerCount();
        boolean animated = state.isAnimated();
        boolean oversized = state.isOversizedInGui();
        List<?> identity = state instanceof TrackingItemStackRenderState tracking
                && tracking.getModelIdentity() instanceof List<?> list ? list : List.of();
        int identities = identity.size();
        model.update(state, Appearance.replacementRenderStack(stack), resolver, context,
                level instanceof ClientLevel client ? client : null, owner, seed);
        if (access.b23mmp$layerCount() > layers) return true;

        // Empty/conditional/composite models can change metadata without adding a layer.
        access.b23mmp$setAnimated(animated);
        state.setOversizedInGui(oversized);
        if (identity.size() > identities) identity.subList(identities, identity.size()).clear();
        return false;
    }

    /** As in updateForLiving, use the context for transforms and the entity's context-dependent seed. */
    public static boolean appendForLiving(ItemStackRenderState state, ItemStack stack, ItemDisplayContext context,
                                          LivingEntity entity, ItemModelResolver resolver, ModelManager manager) {
        if (!append(state, stack, context, entity.level(), entity, entity.getId() + context.ordinal(), resolver, manager)) {
            return false;
        }
        ((ItemStackRenderStateAccessor)state).b23mmp$setDisplayContext(context);
        return true;
    }
}