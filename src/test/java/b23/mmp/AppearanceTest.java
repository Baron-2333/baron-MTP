package b23.mmp;

import b23.mmp.client.CatalogGroups;
import b23.mmp.client.CatalogSearch;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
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
        for (var item : BuiltInRegistries.ITEM) {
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
        int moreDeco = 0, decoNames = 0;
        for (var material : Appearance.Material.values()) {
            if (!material.source.equals("MoreDeco")) continue;
            moreDeco++;
            if (!material.headwear()) throw new AssertionError("MoreDeco only includes wearables");
            for (String name : material.anvilNames()) {
                decoNames++;
                for (var carrier : new net.minecraft.world.item.Item[]{Items.DIAMOND_HELMET, Items.NETHERITE_HELMET}) {
                    var helmetVariant = new ItemStack(carrier);
                    helmetVariant.set(DataComponents.CUSTOM_NAME, Component.literal(name));
                    expect(model, helmetVariant, ItemDisplayContext.HEAD, material.model.getPath());
                }
                var pumpkin = new ItemStack(Items.CARVED_PUMPKIN);
                pumpkin.set(DataComponents.CUSTOM_NAME, Component.literal(name));
                expect(model, pumpkin, ItemDisplayContext.HEAD, null);
            }
        }
        if (moreDeco != 143 || decoNames != 288) {
            throw new AssertionError("Expected 143 MoreDeco headwear models and 288 names; got " + moreDeco + "/" + decoNames);
        }
        verifyMoreDecoCatalog(args);
        var door = new ItemStack(Items.ACACIA_DOOR);
        door.set(DataComponents.CUSTOM_NAME, Component.literal("Broken door"));
        expect(model, door, ItemDisplayContext.GUI, null);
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

    private static void verifyMoreDecoCatalog(String[] args) {
        var materials = Arrays.stream(Appearance.Material.values()).filter(m -> m.source.equals("MoreDeco")).toList();
        var names = materials.stream().map(m -> m.anvilName).toList();
        var ids = materials.stream().map(m -> m.model.getPath()).toList();
        var groups = new CatalogGroups(Collections.nCopies(materials.size(), "MoreDeco"), names, ids);
        var index = materials.stream().map(m -> new CatalogSearch(m.model.getPath(), m.anvilName, m.source,
                "", m.englishName, m.anvilNames())).toList();
        groups.toggle(0);
        if (args.length == 0 || args[0].equals("families")) {
            checkFamilyQueries(groups, index, ids, names, "water_mask_water_mask_", 24,
                    "潜水面罩", "qianshuimianzhao", "qsmz", "underwater mask", "подводная маска");
            checkFamilyQueries(groups, index, ids, names, "o4ku_black_glasses_", 4,
                    "黑色墨镜", "cool black sunglasses");
            checkFamilyQueries(groups, index, ids, names, "povazka_", 8, "臂带", "bidai", "bd", "armband");
            checkFamilyQueries(groups, index, ids, names, "mental_", 4, "波纹", "bowen", "bw", "waves");
        }
        if (args.length == 0 || args[0].equals("fruit")) {
            int heading = -1;
            for (int i = 0; i < groups.visibleRows().size(); i++) {
                var row = groups.visibleRows().get(i);
                if (row.group() && row.label().equals("Fruit Shoot")) heading = i;
            }
            if (heading < 0) throw new AssertionError("Fruit Shoot has no family heading");
            var row = groups.visibleRows().get(heading);
            if (row.count() != 6 || row.colorCount() != 2 || row.expanded()
                    || !ids.get(row.coverIndex()).equals("moredeco/carved_pumpkin_fruit_shoot_fruit_shoot")) {
                throw new AssertionError("Expected six Fruit Shoot variants under the first of two colors: " + row);
            }
            groups.toggle(heading);
            var leaves = groups.visibleRows().subList(heading + 1, heading + 7);
            if (!leaves.stream().map(CatalogGroups.Row::label).toList().equals(List.of("Fruit Shoot", "Fruit Shoot dangerous",
                    "Fruit Shoot Tasty", "Green Fruit Shoot", "Green Fruit Shoot dangerous", "Green Fruit Shoot Tasty"))
                    || leaves.stream().anyMatch(leaf -> leaf.depth() != 2 || !names.get(leaf.materialIndex()).equals(leaf.label()))) {
                throw new AssertionError("Fruit Shoot expansion must preserve the exact anvil names: " + leaves);
            }
        }
    }

    private static void checkFamilyQueries(CatalogGroups groups, List<CatalogSearch> index, List<String> ids,
                                           List<String> names, String prefix, long count, String... queries) {
        String fullPrefix = "moredeco/carved_pumpkin_" + prefix;
        String style = groups.filter(i -> ids.get(i).startsWith(fullPrefix)).getFirst().style();
        var group = groups.visibleRows().stream().filter(row -> row.group() && row.depth() == 1
                && style.equals(row.style())).findFirst().orElseThrow();
        if (group.count() != count || !CatalogGroups.heading(group.label(), true).equals(queries[0])) {
            throw new AssertionError("Unexpected displayed family heading for " + fullPrefix + ": " + group);
        }
        for (String query : queries) {
            var hits = groups.filter(i -> index.get(i).matches(query));
            var hitCount = hits.stream().filter(row -> ids.get(row.materialIndex()).startsWith(fullPrefix)).count();
            if (hitCount != count || hits.stream().anyMatch(row -> row.group() || !names.get(row.materialIndex()).equals(row.label()))) {
                throw new AssertionError(query + ": expected " + count + " exact selectable variants, got " + hitCount);
            }
        }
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
