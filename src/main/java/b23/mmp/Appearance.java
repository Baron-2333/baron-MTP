package b23.mmp;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class Appearance {
    public static final Identifier WITCH_HAT = Identifier.fromNamespaceAndPath("b23_mmp", "witch_hat");
    public static final Identifier IRON_KNIFE = Identifier.fromNamespaceAndPath("b23_mmp", "iron_knife");

    private Appearance() { }

    public static Identifier modelForOwner(ItemStack stack, ItemDisplayContext context, Class<?> ownerType) {
        // Display entities can request the same transforms but are not real wearers or holders.
        if (ownerType == null || (context == ItemDisplayContext.HEAD
                ? !Avatar.class.isAssignableFrom(ownerType) : !LivingEntity.class.isAssignableFrom(ownerType))) return null;
        return modelFor(stack, context);
    }

    public static Identifier modelFor(ItemStack stack, ItemDisplayContext context) {
        if (stack.isEmpty()) return null;
        if (context == ItemDisplayContext.HEAD && stack.getItem() == Items.DIAMOND_HELMET && named(stack, "女巫帽")) {
            return WITCH_HAT;
        }
        if ((context.firstPerson() || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)
                && stack.getItem() == Items.IRON_SWORD && named(stack, "铁刀")) {
            return IRON_KNIFE;
        }
        return null;
    }

    private static boolean named(ItemStack stack, String expected) {
        Component name = stack.get(DataComponents.CUSTOM_NAME);
        return name != null && expected.equals(name.getString());
    }
}
