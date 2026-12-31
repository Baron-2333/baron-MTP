package b23.mmp;

import java.lang.reflect.Method;
import java.util.Objects;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

class AppearanceTest {
    public static void main(String[] args) throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        Method model;
        try {
            model = Class.forName("b23.mmp.Appearance").getMethod("modelFor", ItemStack.class, ItemDisplayContext.class);
        } catch (ClassNotFoundException missing) {
            throw new AssertionError("Appearance selection is not implemented yet", missing);
        }
        // Offline fixture: bootstrap alone does not bind the per-world item components in 26.3.
        for (var item : new net.minecraft.world.item.Item[]{Items.DIAMOND_HELMET, Items.IRON_SWORD, Items.IRON_HELMET}) {
            var holder = BuiltInRegistries.ITEM.get(BuiltInRegistries.ITEM.getKey(item)).orElseThrow();
            if (!holder.areComponentsBound()) holder.bindComponents(DataComponentMap.builder()
                    .set(DataComponents.MAX_STACK_SIZE, 1).set(DataComponents.MAX_DAMAGE, 100)
                    .set(DataComponents.DAMAGE, 0).build());
        }
        ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
        expect(model, helmet, ItemDisplayContext.HEAD, null);
        helmet.set(DataComponents.CUSTOM_NAME, Component.literal("女巫帽"));
        helmet.setDamageValue(21);
        helmet.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        ItemStack wrongItem = new ItemStack(Items.IRON_HELMET);
        wrongItem.set(DataComponents.CUSTOM_NAME, Component.literal("女巫帽"));
        expect(model, wrongItem, ItemDisplayContext.HEAD, null);
        ItemStack before = helmet.copy();
        expect(model, helmet, ItemDisplayContext.HEAD, "witch_hat");
        expect(model, helmet, ItemDisplayContext.GUI, "witch_hat");
        expect(model, helmet, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, "witch_hat");
        if (!ItemStack.isSameItemSameComponents(helmet, before) || helmet.getDamageValue() != 21) {
            throw new AssertionError("Selection must never change the real ItemStack");
        }
        helmet.set(DataComponents.CUSTOM_NAME, Component.literal(" 女巫帽"));
        expect(model, helmet, ItemDisplayContext.HEAD, null);
        helmet.remove(DataComponents.CUSTOM_NAME);
        expect(model, helmet, ItemDisplayContext.HEAD, null);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        expect(model, sword, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, null);
        sword.set(DataComponents.CUSTOM_NAME, Component.literal("女巫帽"));
        expect(model, sword, ItemDisplayContext.HEAD, null);
        sword.set(DataComponents.CUSTOM_NAME, Component.literal("铁刀"));
        for (var hand : new ItemDisplayContext[]{ItemDisplayContext.FIRST_PERSON_LEFT_HAND,
                ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, ItemDisplayContext.THIRD_PERSON_LEFT_HAND,
                ItemDisplayContext.THIRD_PERSON_RIGHT_HAND}) expect(model, sword, hand, "iron_knife");
        expect(model, sword, ItemDisplayContext.GUI, "iron_knife");
        expect(model, sword, ItemDisplayContext.GROUND, "iron_knife");
        for (var nonHand : new ItemDisplayContext[]{ItemDisplayContext.HEAD, ItemDisplayContext.FIXED})
            expect(model, sword, nonHand, null);
        sword.setDamageValue(11);
        ItemStack swordBefore = sword.copy();
        expect(model, sword, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, "iron_knife");
        if (!ItemStack.isSameItemSameComponents(sword, swordBefore)) throw new AssertionError("Sword changed");
        expect(model, ItemStack.EMPTY, ItemDisplayContext.HEAD, null);
        helmet.set(DataComponents.CUSTOM_NAME, Component.literal("女巫帽"));
        Method scoped = model.getDeclaringClass().getMethod("modelForOwner", ItemStack.class, ItemDisplayContext.class, Class.class);
        checkOwner(scoped, helmet, ItemDisplayContext.GUI, null, "witch_hat");
        checkOwner(scoped, sword, ItemDisplayContext.GUI, null, "iron_knife");
        checkOwner(scoped, helmet, ItemDisplayContext.GROUND, ItemEntity.class, "witch_hat");
        checkOwner(scoped, sword, ItemDisplayContext.GROUND, ItemEntity.class, "iron_knife");
        checkOwner(scoped, helmet, ItemDisplayContext.GROUND, Display.ItemDisplay.class, null);
        checkOwner(scoped, sword, ItemDisplayContext.GUI, Display.ItemDisplay.class, null);
        checkOwner(scoped, helmet, ItemDisplayContext.HEAD, Display.ItemDisplay.class, null);
        checkOwner(scoped, helmet, ItemDisplayContext.HEAD, LivingEntity.class, null);
        checkOwner(scoped, helmet, ItemDisplayContext.HEAD, Avatar.class, "witch_hat");
        checkOwner(scoped, sword, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, Display.ItemDisplay.class, null);
        checkOwner(scoped, sword, ItemDisplayContext.FIRST_PERSON_LEFT_HAND, null, null);
        checkOwner(scoped, sword, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, LivingEntity.class, "iron_knife");
        checkOwner(scoped, sword, ItemDisplayContext.FIRST_PERSON_LEFT_HAND, Avatar.class, "iron_knife");
        for (var material : Appearance.Material.values()) {
            ItemStack preview = material.previewStack();
            expect(model, preview, ItemDisplayContext.GUI, material.model.getPath());
            if (preview == material.previewStack() || !ItemStack.isSameItemSameComponents(preview, material.previewStack())) {
                throw new AssertionError("Preview must be an independent named stack: " + material);
            }
        }
        System.out.println("AppearanceTest: matching, contexts, render owners, preview, reset and unchanged stack passed");
    }

    private static void checkOwner(Method model, ItemStack stack, ItemDisplayContext context, Class<?> owner,
                                   String id) throws Exception {
        Object expected = id == null ? null : Identifier.fromNamespaceAndPath("b23_mmp", id);
        Object actual = model.invoke(null, stack, context, owner);
        if (!Objects.equals(expected, actual)) throw new AssertionError(owner + " " + context + ": expected " + expected + ", got " + actual);
    }

    private static void expect(Method model, ItemStack stack, ItemDisplayContext context, String id) throws Exception {
        Object want = id == null ? null : Identifier.fromNamespaceAndPath("b23_mmp", id);
        Object actual = model.invoke(null, stack, context);
        if (!Objects.equals(want, actual)) throw new AssertionError(context + ": expected " + want + ", got " + actual);
    }
}
