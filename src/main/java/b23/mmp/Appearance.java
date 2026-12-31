package b23.mmp;

import java.util.function.Supplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class Appearance {
    public enum Material {
        WITCH_HAT("witch_hat", "女巫帽", "Witch Hat", "Trickster", () -> Items.DIAMOND_HELMET),
        IRON_KNIFE("iron_knife", "铁刀", "Iron Knife", "Farmer’s Delight", () -> Items.IRON_SWORD);

        public final Identifier model;
        public final String anvilName;
        public final String englishName;
        public final String source;
        private final Supplier<Item> base;

        Material(String model, String anvilName, String englishName, String source, Supplier<Item> base) {
            this.model = Identifier.fromNamespaceAndPath("b23_mmp", model);
            this.anvilName = anvilName;
            this.englishName = englishName;
            this.source = source;
            this.base = base;
        }

        public ItemStack previewStack() {
            ItemStack stack = new ItemStack(base.get());
            stack.set(DataComponents.CUSTOM_NAME, Component.literal(anvilName));
            return stack;
        }
    }

    public static final Identifier WITCH_HAT = Material.WITCH_HAT.model;
    public static final Identifier IRON_KNIFE = Material.IRON_KNIFE.model;
    private static final Material[] MATERIALS = Material.values();

    private Appearance() { }

    public static Identifier modelForOwner(ItemStack stack, ItemDisplayContext context, Class<?> ownerType) {
        // A display entity can request any pose; a pose alone does not identify the render path.
        if (ownerType != null && Display.class.isAssignableFrom(ownerType)) return null;
        boolean eligible = switch (context) {
            case GUI -> true;
            case GROUND -> ownerType != null && ItemEntity.class.isAssignableFrom(ownerType);
            case HEAD -> ownerType != null && Avatar.class.isAssignableFrom(ownerType);
            case FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND ->
                    ownerType != null && LivingEntity.class.isAssignableFrom(ownerType);
            default -> false;
        };
        return eligible ? modelFor(stack, context) : null;
    }

    /** Call only after a replacement model is available; keep the real item untouched. */
    public static ItemStack replacementRenderStack(ItemStack original) {
        boolean foil = original.hasFoil();
        boolean trim = original.get(DataComponents.TRIM) != null;
        if (!foil && !trim) return original;
        ItemStack renderStack = original.copy();
        if (foil) renderStack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
        if (trim) renderStack.remove(DataComponents.TRIM);
        return renderStack;
    }

    public static Identifier modelFor(ItemStack stack, ItemDisplayContext context) {
        if (stack.isEmpty()) return null;
        Component name = stack.get(DataComponents.CUSTOM_NAME);
        if (name == null) return null;
        for (Material material : MATERIALS) {
            if (stack.getItem() != material.base.get() || !material.anvilName.equals(name.getString())) continue;
            boolean shown = switch (context) {
                case GUI, GROUND, FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND,
                        THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND -> true;
                case HEAD -> material == Material.WITCH_HAT;
                default -> false;
            };
            return shown ? material.model : null;
        }
        return null;
    }
}
