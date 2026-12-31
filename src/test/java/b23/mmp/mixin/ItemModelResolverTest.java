package b23.mmp.mixin;

import b23.mmp.Appearance.Material;
import b23.mmp.client.ReplacementModels;
import java.lang.reflect.Field;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.client.renderer.item.EmptyModel;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.item.equipment.trim.TrimPattern;

class ItemModelResolverTest {
    public static void main(String[] args) throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        var holder = BuiltInRegistries.ITEM.get(BuiltInRegistries.ITEM.getKey(Items.DIAMOND_HELMET)).orElseThrow();
        if (!holder.areComponentsBound()) holder.bindComponents(DataComponentMap.builder()
                .set(DataComponents.MAX_STACK_SIZE, 1).build());
        ItemStack original = Material.WITCH_HAT.previewStack();
        Identifier originalId = Identifier.withDefaultNamespace("diamond_helmet");
        original.set(DataComponents.ITEM_MODEL, originalId);
        original.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        var label = Component.literal("Fixture");
        var trim = new ArmorTrim(Holder.direct(new TrimMaterial(originalId, label)),
                Holder.direct(new TrimPattern(originalId, label, false)));
        original.set(DataComponents.TRIM, trim);
        ItemStack before = original.copy();
        for (String scenario : new String[]{"empty", "prepopulated", "success"}) {
            boolean success = scenario.equals("success");
            boolean previous = !scenario.equals("empty");
            var state = new State();
            var previousLayer = previous ? state.newLayer() : null;
            if (previous) state.appendModelIdentityElement("previous");
            boolean[] called = new boolean[2];
            ItemModel replacement = success ? (s, stack, resolver, context, level, owner, seed) -> {
                check(stack != original && !stack.hasFoil() && stack.get(DataComponents.TRIM) == null,
                        "Replacement must receive only the render copy without foil/trim");
                check(context == ItemDisplayContext.GUI && seed == 37 && s == state, "Render arguments change");
                called[0] = true;
                s.appendModelIdentityElement("replacement");
                s.newLayer();
            } : EmptyModel.INSTANCE;
            var manager = new ModelManager(null, null, null) {
                @Override public ItemModel getItemModel(Identifier id) {
                    if (id.equals(Material.WITCH_HAT.model)) return replacement;
                    check(id.equals(originalId), "Wrong vanilla model ID");
                    return (s, stack, resolver, context, level, owner, seed) -> {
                        check(stack == original && stack.hasFoil() && trim.equals(stack.get(DataComponents.TRIM)),
                                "Vanilla must receive the original stack with foil and trim");
                        called[1] = true;
                        s.appendModelIdentityElement("vanilla");
                        s.newLayer();
                    };
                }
            };
            var resolver = new ItemModelResolver(manager);
            boolean replaced = ReplacementModels.append(state, original, ItemDisplayContext.GUI, null, null, 37,
                    resolver, manager);
            check(success == replaced, success ? "Replacement with layers must cancel vanilla"
                    : "Zero-layer replacement must not cancel vanilla: " + scenario);
            if (!replaced) resolver.appendItemLayers(state, original, ItemDisplayContext.GUI, null, null, 37);
            check(success == called[0] && success != called[1], "Run exactly the expected replacement or vanilla model");
            check(!state.isEmpty() && ItemStack.isSameItemSameComponents(original, before), "Original components changed");
            check(state.b23mmp$layerCount() == (previous ? 2 : 1), "Exactly one new layer; preserve pre-existing layer count");
            check(state.getModelIdentity().equals(previous ? List.of("previous", success ? "replacement" : "vanilla")
                    : List.of("vanilla")), "Zero-layer model must not affect the fallback identity");
            if (previous) {
                var layers = ItemStackRenderState.class.getDeclaredField("layers");
                layers.setAccessible(true);
                check(((Object[])layers.get(state))[0] == previousLayer, "Previous layer changed");
            }
        }
        System.out.println("ItemModelResolverTest: empty and prepopulated fallback, successful replacement, unchanged originals passed");
    }

    // Offline only: connect the production accessor contract to the real game's fields without starting Fabric.
    private static final class State extends TrackingItemStackRenderState implements ItemStackRenderStateAccessor {
        private final Field count = field("activeLayerCount");
        private final Field display = field("displayContext");
        private final Field animated = field("animated");

        @Override public int b23mmp$layerCount() {
            try { return count.getInt(this); }
            catch (IllegalAccessException e) { throw new AssertionError(e); }
        }

        @Override public void b23mmp$setDisplayContext(ItemDisplayContext context) { write(display, context); }

        @Override public void b23mmp$setAnimated(boolean value) { write(animated, value); }

        private void write(Field field, Object value) {
            try { field.set(this, value); }
            catch (IllegalAccessException e) { throw new AssertionError(e); }
        }

        private static Field field(String name) {
            try {
                var field = ItemStackRenderState.class.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
        }
    }

    private static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
