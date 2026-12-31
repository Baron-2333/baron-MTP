package b23.mmp;

import java.lang.reflect.Method;
import java.util.Objects;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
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
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.item.equipment.trim.TrimPattern;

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
        for (var item : new net.minecraft.world.item.Item[]{Items.DIAMOND_HELMET, Items.IRON_SWORD, Items.IRON_HELMET, Items.NETHERITE_HELMET, Items.DIAMOND_BOOTS, Items.NETHERITE_BOOTS}) {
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
        int imported = 0;
        var names = new java.util.HashSet<String>();
        for (var material : Appearance.Material.values()) {
            if (!material.source.equals("More Hats")) continue;
            imported++;
            if (!names.add(material.anvilName)) throw new AssertionError("Duplicate hat name: " + material.anvilName);
            var stack = material.previewStack();
            if (stack.getItem() != Items.DIAMOND_HELMET) throw new AssertionError("Wrong carrier");
            for (var context : new ItemDisplayContext[]{ItemDisplayContext.GUI, ItemDisplayContext.GROUND,
                    ItemDisplayContext.HEAD, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND}) {
                expect(model, stack, context, material.model.getPath());
            }
            ItemStack wrong = new ItemStack(Items.IRON_HELMET);
            wrong.set(DataComponents.CUSTOM_NAME, Component.literal(material.anvilName));
            expect(model, wrong, ItemDisplayContext.HEAD, null);
        }
        if (imported != 76 || !names.containsAll(java.util.List.of("Crown [gold]", "Knighthelmet", "Divingmask [3]"))) {
            throw new AssertionError("Expected 76 More Hats mappings; got " + imported);
        }
        for (var material : Appearance.Material.values()) {
            if (!material.headwear() || material.source.equals("Artifacts")) continue;
            ItemStack netherite = new ItemStack(Items.NETHERITE_HELMET);
            netherite.set(DataComponents.CUSTOM_NAME, Component.literal(material.anvilName));
            for (var context : new ItemDisplayContext[]{ItemDisplayContext.HEAD, ItemDisplayContext.GUI,
                    ItemDisplayContext.GROUND, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND}) {
                expect(model, netherite, context, material.model.getPath());
            }
            ItemStack unrelated = new ItemStack(Items.IRON_HELMET);
            unrelated.set(DataComponents.CUSTOM_NAME, Component.literal(material.anvilName));
            expect(model, unrelated, ItemDisplayContext.HEAD, null);
        }
        var artifactIds = new java.util.HashSet<String>();
        for (var material : Appearance.Material.values()) {
            if (!material.source.equals("Artifacts")) continue;
            String path = material.model.getPath();
            artifactIds.add(path);
            boolean feet = path.endsWith("/bunny_hoppers");
            for (var carrier : feet ? new net.minecraft.world.item.Item[]{Items.DIAMOND_BOOTS, Items.NETHERITE_BOOTS}
                                    : new net.minecraft.world.item.Item[]{Items.DIAMOND_HELMET, Items.NETHERITE_HELMET}) {
                var stack = new ItemStack(carrier);
                stack.set(DataComponents.CUSTOM_NAME, Component.literal(material.anvilName));
                expect(model, stack, ItemDisplayContext.GUI, path);
                expect(model, stack, ItemDisplayContext.HEAD, null); // Uses the animated armor layer, not the item icon.
                stack.set(DataComponents.CUSTOM_NAME, Component.literal(material.englishName));
                expect(model, stack, ItemDisplayContext.GUI, path);
                var slot = feet ? net.minecraft.world.entity.EquipmentSlot.FEET : net.minecraft.world.entity.EquipmentSlot.HEAD;
                if (b23.mmp.client.artifacts.ArtifactWearables.match(stack, slot) != material) {
                    throw new AssertionError("Exact English must also trigger the worn mesh: " + material.englishName);
                }
                stack.set(DataComponents.CUSTOM_NAME, Component.literal(material.englishName.toLowerCase(java.util.Locale.ROOT)));
                expect(model, stack, ItemDisplayContext.GUI, null);
                if (path.endsWith("/novelty_drinking_hat")) {
                    for (String name : java.util.List.of("新型饮水帽", "新颖饮水帽")) {
                        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
                        expect(model, stack, ItemDisplayContext.GUI, path);
                    }
                }
            }
            var wrongSlot = new ItemStack(feet ? Items.DIAMOND_HELMET : Items.DIAMOND_BOOTS);
            wrongSlot.set(DataComponents.CUSTOM_NAME, Component.literal(material.anvilName));
            expect(model, wrongSlot, ItemDisplayContext.GUI, null);
            wrongSlot.set(DataComponents.CUSTOM_NAME, Component.literal(material.englishName));
            expect(model, wrongSlot, ItemDisplayContext.GUI, null);
        }
        if (!artifactIds.equals(java.util.Set.of("artifacts/bunny_hoppers", "artifacts/snorkel", "artifacts/night_vision_goggles",
                "artifacts/plastic_drinking_hat", "artifacts/novelty_drinking_hat", "artifacts/villager_hat",
                "artifacts/superstitious_hat", "artifacts/anglers_hat", "artifacts/cowboy_hat"))) {
            throw new AssertionError("Expected exactly nine named Artifacts appearances; got " + artifactIds);
        }
        verifyPreviewInstructions();
        var label = Appearance.Material.WITCH_HAT.carrierLabel();
        if (!(label.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents both)
                || both.getArgs().length != 2
                || !(((Component)both.getArgs()[0]).getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents diamond)
                || !(((Component)both.getArgs()[1]).getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents netheriteLabel)
                || !diamond.getKey().equals("item.minecraft.diamond_helmet")
                || !netheriteLabel.getKey().equals("item.minecraft.netherite_helmet")) {
            throw new AssertionError("Hat instructions must offer both allowed helmets");
        }
        ItemStack netherite = new ItemStack(Items.NETHERITE_HELMET);
        netherite.set(DataComponents.CUSTOM_NAME, Component.literal("铁刀"));
        expect(model, netherite, ItemDisplayContext.GUI, null);
        verifyReplacementRenderStack(helmet, sword, wrongItem);
        System.out.println("AppearanceTest: match scope, preview, no replacement foil/trim and unchanged originals passed");
    }

    private static void verifyPreviewInstructions() throws Exception {
        Method baseItemLabel;
        try {
            baseItemLabel = Appearance.Material.class.getMethod("baseItemLabel");
        } catch (NoSuchMethodException e) {
            throw new AssertionError("The catalog must expose the required carrier, not just the anvil name", e);
        }
        for (var material : Appearance.Material.values()) {
            ItemStack sample = material.previewStack();
            Component shown = (Component) baseItemLabel.invoke(material);
            String key = sample.getItem().getDescriptionId();
            if (!(shown.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents label)
                    || !key.equals(label.getKey()) || !material.anvilName.equals(sample.getHoverName().getString())) {
                throw new AssertionError("Catalog carrier and exact name must match the rules: " + material);
            }
        }
        if (!Appearance.Material.IRON_KNIFE.previewStack().getItem().getDescriptionId().equals("item.minecraft.iron_sword")
                || !Appearance.Material.WITCH_HAT.previewStack().getItem().getDescriptionId().equals("item.minecraft.diamond_helmet")) {
            throw new AssertionError("The legacy rules must keep their carrier");
        }
    }

    private static void verifyReplacementRenderStack(ItemStack helmet, ItemStack sword, ItemStack wrongItem) {
        Identifier fixtureId = Identifier.fromNamespaceAndPath("b23_mmp", "trim_fixture");
        Component label = Component.literal("Fixture");
        ArmorTrim trim = new ArmorTrim(Holder.direct(new TrimMaterial(fixtureId, label)),
                Holder.direct(new TrimPattern(fixtureId, label, false)));
        helmet.set(DataComponents.TRIM, trim);
        wrongItem.set(DataComponents.TRIM, trim);
        wrongItem.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        helmet.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        var fixtureEnchantment = new Enchantment(label,
                Enchantment.definition(HolderSet.direct(Holder.direct(Items.IRON_SWORD)), 1, 1,
                        Enchantment.constantCost(1), Enchantment.constantCost(10), 1),
                HolderSet.direct(), DataComponentMap.EMPTY);
        var enchantments = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        enchantments.set(Holder.direct(fixtureEnchantment), 1);
        sword.set(DataComponents.ENCHANTMENTS, enchantments.toImmutable());
        if (!sword.hasFoil()) throw new AssertionError("Fixture must have natural enchantment foil");
        for (ItemStack original : new ItemStack[]{helmet, sword}) {
            ItemStack before = original.copy();
            ItemStack renderStack = Appearance.replacementRenderStack(original);
            if (renderStack == original || renderStack.hasFoil() || renderStack.get(DataComponents.TRIM) != null
                    || renderStack.getItem() != before.getItem() || renderStack.getDamageValue() != before.getDamageValue()
                    || !Objects.equals(renderStack.get(DataComponents.CUSTOM_NAME), before.get(DataComponents.CUSTOM_NAME))
                    || !Objects.equals(renderStack.get(DataComponents.ENCHANTMENTS), before.get(DataComponents.ENCHANTMENTS))
                    || !ItemStack.isSameItemSameComponents(original, before)) {
                throw new AssertionError("Only the render copy loses foil and trim");
            }
        }
        var undecorated = Appearance.Material.WITCH_HAT.previewStack();
        if (Appearance.replacementRenderStack(undecorated) != undecorated) throw new AssertionError("Unadorned render stacks need no copy");
        if (Appearance.modelForOwner(wrongItem, ItemDisplayContext.GUI, null) != null
                || !wrongItem.hasFoil() || !trim.equals(wrongItem.get(DataComponents.TRIM))) {
            throw new AssertionError("Unmatched items must still use the untouched vanilla stack");
        }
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
