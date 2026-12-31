package b23.mmp.client;

import b23.mmp.Appearance.Category;
import java.util.function.BiConsumer;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Applies one available appearance to a fresh vanilla player render state, never the player. */
public final class PreviewEquipment {
    private PreviewEquipment() { }

    public static void applyWearable(AvatarRenderState state, Category slot, ItemStack sample) {
        if (slot == Category.HEAD) {
            state.headEquipment = sample;
            state.headItem.clear();
            state.wornHeadType = null;
            state.wornHeadProfile = null;
        } else if (slot == Category.FEET) {
            state.feetEquipment = sample;
        }
    }

    public static boolean apply(AvatarRenderState state, Category slot, ItemStack sample,
                             BiConsumer<ItemStackRenderState, ItemDisplayContext> model) {
        boolean left = state.mainArm == HumanoidArm.LEFT;
        ItemDisplayContext context = switch (slot) {
            case HEAD -> ItemDisplayContext.HEAD;
            case HAND -> left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
            case CHEST, LEGS, FEET -> null;
        };
        if (context == null) return true;
        var probe = new ItemStackRenderState();
        model.accept(probe, context);
        if (probe.isEmpty()) return true; // No change: preserve the already extracted vanilla state.
        switch (slot) {
            case HEAD -> {
                state.headItem.clear();
                model.accept(state.headItem, ItemDisplayContext.HEAD);
                if (state.headItem.isEmpty()) return false;
                state.headEquipment = ItemStack.EMPTY;
                state.wornHeadType = null;
                state.wornHeadProfile = null;
            }
            case HAND -> {
                var hand = state.getMainHandItemState();
                hand.clear();
                model.accept(hand, context);
                if (hand.isEmpty()) return false;
                if (left) {
                    state.leftHandItemStack = sample;
                    state.leftArmPose = ArmPose.ITEM;
                } else {
                    state.rightHandItemStack = sample;
                    state.rightArmPose = ArmPose.ITEM;
                }
                if (state.isUsingItem && state.useItemHand == InteractionHand.MAIN_HAND) {
                    state.isUsingItem = false;
                    state.heldOnHead.clear();
                }
            }
            // No catalog materials currently target these slots; preserve vanilla armor state.
            case CHEST, LEGS, FEET -> { }
        }
        return true;
    }
}
