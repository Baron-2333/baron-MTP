package b23.mmp.client;

import b23.mmp.Appearance.Category;
import b23.mmp.Appearance.Material;
import b23.mmp.client.artifacts.ArtifactWearables;
import net.minecraft.world.entity.EquipmentSlot;
import java.util.function.BiPredicate;
import net.minecraft.SharedConstants;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

class PreviewEquipmentTest {
    public static void main(String[] args) throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        for (Item item : new Item[]{Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS,
                Items.DIAMOND_BOOTS, Items.DIAMOND_SWORD, Items.SHIELD, Items.IRON_SWORD}) {
            var holder = BuiltInRegistries.ITEM.get(BuiltInRegistries.ITEM.getKey(item)).orElseThrow();
            if (!holder.areComponentsBound()) holder.bindComponents(DataComponentMap.builder()
                    .set(DataComponents.MAX_STACK_SIZE, 1).build());
        }
        var helmet = new ItemStack(Items.DIAMOND_HELMET);
        var chest = new ItemStack(Items.DIAMOND_CHESTPLATE);
        var legs = new ItemStack(Items.DIAMOND_LEGGINGS);
        var feet = new ItemStack(Items.DIAMOND_BOOTS);
        var sword = new ItemStack(Items.DIAMOND_SWORD);
        var shield = new ItemStack(Items.SHIELD);
        var hat = Material.WITCH_HAT.previewStack();
        var knife = Material.IRON_KNIFE.previewStack();
        for (HumanoidArm arm : HumanoidArm.values()) {
            var state = new AvatarRenderState();
            state.mainArm = arm;
            state.headEquipment = helmet;
            state.chestEquipment = chest;
            state.legsEquipment = legs;
            state.feetEquipment = feet;
            state.leftHandItemStack = arm == HumanoidArm.LEFT ? sword : shield;
            state.rightHandItemStack = arm == HumanoidArm.RIGHT ? sword : shield;
            state.leftHandItemState.newLayer();
            state.rightHandItemState.newLayer();
            state.isUsingItem = true;
            state.useItemHand = InteractionHand.OFF_HAND;
            var offState = arm == HumanoidArm.LEFT ? state.rightHandItemState : state.leftHandItemState;
            var mainState = state.getMainHandItemState();
            var handContext = arm == HumanoidArm.LEFT ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
            state.headItem.newLayer();
            state.useItemHand = InteractionHand.MAIN_HAND;
            state.heldOnHead.newLayer();
            for (boolean vanillaRendered : new boolean[]{false, true}) {
                BiPredicate<ItemStackRenderState, ItemDisplayContext> noReplacement = (render, context) -> {
                    if (vanillaRendered) render.newLayer();
                    return false;
                };
                check(PreviewEquipment.apply(state, Category.HEAD, hat, noReplacement)
                        && PreviewEquipment.apply(state, Category.HAND, knife, noReplacement), "Missing replacements do not touch preview");
                check(state.headEquipment == helmet && !state.headItem.isEmpty() && state.getMainHandItemStack() == sword
                        && !mainState.isEmpty() && state.isUsingItem && !state.heldOnHead.isEmpty(), "Vanilla fallback must not replace preview equipment");
            }
            state.useItemHand = InteractionHand.OFF_HAND;
            state.heldOnHead.clear();
            BiPredicate<ItemStackRenderState, ItemDisplayContext> headModel = (render, context) -> {
                check(context == ItemDisplayContext.HEAD && render.isEmpty(), "clear only the old head model");
                render.newLayer();
                return true;
            };
            check(PreviewEquipment.apply(state, Category.HEAD, hat, headModel), "hat should apply");
            check(state.headEquipment.isEmpty() && !state.headItem.isEmpty(), "hat replaces diamond helmet render");
            check(state.chestEquipment == chest && state.legsEquipment == legs && state.feetEquipment == feet,
                    "hat leaves the other three real armor pieces intact");
            check(state.getMainHandItemStack() == sword && !mainState.isEmpty() && !offState.isEmpty() && state.isUsingItem,
                    "hat leaves real main/off-hand renders and use untouched");
            state.headEquipment = helmet;
            BiPredicate<ItemStackRenderState, ItemDisplayContext> handModel = (render, context) -> {
                check(render != offState && context == handContext && render.isEmpty(), "probe and replace only the correct main arm");
                render.newLayer();
                return true;
            };
            check(PreviewEquipment.apply(state, Category.HAND, knife, handModel), "knife should apply");
            check(state.getMainHandItemStack() == knife && state.getArmPose(arm) == ArmPose.ITEM && !offState.isEmpty(),
                    "knife replaces only the main hand");
            check(state.getArmPose(arm) == ArmPose.ITEM && state.isUsingItem
                    && (arm == HumanoidArm.LEFT ? state.rightHandItemStack : state.leftHandItemStack) == shield,
                    "keep the actual shield and its offhand use");
            check(state.headEquipment == helmet && state.chestEquipment == chest && state.legsEquipment == legs
                    && state.feetEquipment == feet, "hand preview preserves full diamond armor");
            state.useItemHand = InteractionHand.MAIN_HAND;
            state.heldOnHead.newLayer();
            check(PreviewEquipment.apply(state, Category.HAND, knife, handModel), "knife should apply when using main hand");
            check(!state.isUsingItem && state.heldOnHead.isEmpty(), "replacing an active main-hand item clears its use pose");
        }
        var wearableState = new AvatarRenderState();
        wearableState.headEquipment = helmet;
        wearableState.chestEquipment = chest;
        wearableState.legsEquipment = legs;
        wearableState.feetEquipment = feet;
        wearableState.rightHandItemStack = sword;
        int baked = 0;
        for (var material : Material.values()) {
            if (!material.armorMesh()) continue;
            var root = ArtifactWearables.bake(material);
            boolean boot = material.category() == Category.FEET;
            check(boot ? !root.getChild("left_leg").isEmpty() && !root.getChild("right_leg").isEmpty()
                       : !root.getChild("head").isEmpty(), "real meshes use the correct body parts");
            var sample = material.previewStack();
            check(ArtifactWearables.match(sample, boot ? EquipmentSlot.FEET : EquipmentSlot.HEAD) == material
                    && ArtifactWearables.match(sample, boot ? EquipmentSlot.HEAD : EquipmentSlot.FEET) == null,
                    "wearable binds only its own slot");
            baked++;
        }
        check(baked == 9, "all nine Artifacts meshes baked");
        var boots = Material.ART_BUNNY_HOPPERS.previewStack();
        PreviewEquipment.applyWearable(wearableState, Category.FEET, boots);
        check(wearableState.feetEquipment == boots && wearableState.headEquipment == helmet
                && wearableState.chestEquipment == chest && wearableState.legsEquipment == legs
                && wearableState.rightHandItemStack == sword, "boots replace only feet in preview");
        check(helmet.get(DataComponents.CUSTOM_NAME) == null && sword.get(DataComponents.CUSTOM_NAME) == null,
                "real item stacks never change");
        System.out.println("PreviewEquipmentTest: diamond armor, both main arms, real offhand and no live mutation passed");
    }

    private static void check(boolean ok, String reason) { if (!ok) throw new AssertionError(reason); }
}
