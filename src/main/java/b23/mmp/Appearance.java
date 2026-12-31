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
    public enum Category { HEAD, CHEST, LEGS, FEET, HAND }

    public enum Material {
        WITCH_HAT("witch_hat", "女巫帽", "Witch Hat", "Trickster", () -> Items.DIAMOND_HELMET),
        IRON_KNIFE("iron_knife", "铁刀", "Iron Knife", "Farmer’s Delight", () -> Items.IRON_SWORD),
        MH_ARCHEDCROWN("more_hats/archedcrown", "Archedcrown"),
        MH_BANANA("more_hats/banana", "Banana"),
        MH_BEANIEBLACK("more_hats/beanieblack", "Beanie [black]"),
        MH_BEANIEBLUE("more_hats/beanieblue", "Beanie [blue]"),
        MH_BEANIEGRAY("more_hats/beaniegray", "Beanie [gray]"),
        MH_BEANIEGREEN("more_hats/beaniegreen", "Beanie [green]"),
        MH_BEANIERED("more_hats/beaniered", "Beanie [red]"),
        MH_BUNNYMASK("more_hats/bunnymask", "Bunnymask"),
        MH_CAPBLACK("more_hats/capblack", "Cap [black]"),
        MH_CAPBLUE("more_hats/capblue", "Cap [blue]"),
        MH_CAPRED("more_hats/capred", "Cap [red]"),
        MH_CAPWHITE("more_hats/capwhite", "Cap [white]"),
        MH_CHEFHATBLACK("more_hats/chefhatblack", "Chefhat [black]"),
        MH_CHEFHATWHITE("more_hats/chefhatwhite", "Chefhat [white]"),
        MH_CHRISTMASHATBLUE("more_hats/christmashatblue", "Christmashat [blue]"),
        MH_CHRISTMASHATGREEN("more_hats/christmashatgreen", "Christmashat [green]"),
        MH_CHRISTMASHATRED("more_hats/christmashatred", "Christmashat [red]"),
        MH_CIGARETTE("more_hats/cigarette", "Cigarette [1]"),
        MH_CIGARETTE2("more_hats/cigarette2", "Cigarette [2]"),
        MH_CIGARETTE3("more_hats/cigarette3", "Cigarette [3]"),
        MH_COWBOYHATBLACK("more_hats/cowboyhatblack", "Cowboyhat [black]"),
        MH_COWBOYHATBROWN("more_hats/cowboyhatbrown", "Cowboyhat [brown]"),
        MH_CROWNGOLD("more_hats/crowngold", "Crown [gold]"),
        MH_CROWNSILVER("more_hats/crownsilver", "Crown [silver]"),
        MH_DEERANTLERS("more_hats/deerantlers", "Deerantlers"),
        MH_DIVINGMASK("more_hats/divingmask", "Divingmask [1]"),
        MH_DIVINGMASK2("more_hats/divingmask2", "Divingmask [2]"),
        MH_DIVINGMASK3("more_hats/divingmask3", "Divingmask [3]"),
        MH_DWARFFACE("more_hats/dwarfface", "Dwarfface [1]"),
        MH_DWARFFACE2("more_hats/dwarfface2", "Dwarfface [2]"),
        MH_DWARFFACE3("more_hats/dwarfface3", "Dwarfface [3]"),
        MH_GHOST("more_hats/ghost", "Ghost"),
        MH_GROUCHOGLASSES("more_hats/grouchoglasses", "Grouchoglasses [1]"),
        MH_GROUCHOGLASSES2("more_hats/grouchoglasses2", "Grouchoglasses [2]"),
        MH_GROUCHOGLASSES3("more_hats/grouchoglasses3", "Grouchoglasses [3]"),
        MH_HALOOFTHESUN("more_hats/haloofthesun", "Haloofthesun"),
        MH_HOTDOG("more_hats/hotdog", "Hotdog"),
        MH_IMPHORNS("more_hats/imphorns", "Imphorns"),
        MH_JESTERHAT("more_hats/jesterhat", "Jesterhat"),
        MH_KNIGHTHELMET("more_hats/knighthelmet", "Knighthelmet"),
        MH_MANIACMASK("more_hats/maniacmask", "Maniacmask"),
        MH_MINERHATRED("more_hats/minerhatred", "Minerhat [red]"),
        MH_MINERHATWHITE("more_hats/minerhatwhite", "Minerhat [white]"),
        MH_MINERHATYELLOW("more_hats/minerhatyellow", "Minerhat [yellow]"),
        MH_NUTCRACKERHAT("more_hats/nutcrackerhat", "Nutcrackerhat"),
        MH_SCARFBROWN("more_hats/scarfbrown", "Scarf [brown]"),
        MH_SCARFGRAY("more_hats/scarfgray", "Scarf [gray]"),
        MH_SCARFGREEN("more_hats/scarfgreen", "Scarf [green]"),
        MH_SCARFPINK("more_hats/scarfpink", "Scarf [pink]"),
        MH_SCARFPURPLE("more_hats/scarfpurple", "Scarf [purple]"),
        MH_SOMBREROBLUE("more_hats/sombreroblue", "Sombrero [blue]"),
        MH_SOMBREROPURPLE("more_hats/sombreropurple", "Sombrero [purple]"),
        MH_SOMBRERORED("more_hats/sombrerored", "Sombrero [red]"),
        MH_STRAWHATBLUE("more_hats/strawhatblue", "Strawhat [blue]"),
        MH_STRAWHATPURPLE("more_hats/strawhatpurple", "Strawhat [purple]"),
        MH_STRAWHATRED("more_hats/strawhatred", "Strawhat [red]"),
        MH_STRAWHATWHITE("more_hats/strawhatwhite", "Strawhat [white]"),
        MH_SUNGLASSES("more_hats/sunglasses", "Sunglasses [1]"),
        MH_SUNGLASSES2("more_hats/sunglasses2", "Sunglasses [2]"),
        MH_SUNGLASSES3("more_hats/sunglasses3", "Sunglasses [3]"),
        MH_TOPHATDARK("more_hats/tophatdark", "Tophat [dark]"),
        MH_TOPHAT("more_hats/tophat", "Tophat [red]"),
        MH_TRAFFICCONE("more_hats/trafficcone", "Trafficcone"),
        MH_TRASHLID("more_hats/trashlid", "Trashlid"),
        MH_TV("more_hats/tv", "Tv"),
        MH_USHANKABROWN("more_hats/ushankabrown", "Ushanka [brown]"),
        MH_USHANKAGRAY("more_hats/ushankagray", "Ushanka [gray]"),
        MH_USHANKAGREEN("more_hats/ushankagreen", "Ushanka [green]"),
        MH_USHANKAPINK("more_hats/ushankapink", "Ushanka [pink]"),
        MH_WITCHHATGRAY("more_hats/witchhatgray", "Witchhat [gray]"),
        MH_WITCHHATGREEN("more_hats/witchhatgreen", "Witchhat [green]"),
        MH_WITCHHATPURPLE("more_hats/witchhatpurple", "Witchhat [purple]"),
        MH_WOLFEARSBLUE("more_hats/wolfearsblue", "Wolfears [blue]"),
        MH_WOLFEARSGRAY("more_hats/wolfearsgray", "Wolfears [gray]"),
        MH_WOLFEARSORANGE("more_hats/wolfearsorange", "Wolfears [orange]"),
        MH_WOLFEARSWHITE("more_hats/wolfearswhite", "Wolfears [white]");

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

        Material(String model, String exactName) {
            this(model, exactName, exactName, "More Hats", () -> Items.DIAMOND_HELMET);
        }

        public Category category() { return base.get() == Items.DIAMOND_HELMET ? Category.HEAD : Category.HAND; }

        public boolean headwear() { return category() == Category.HEAD; }

        public boolean accepts(Item item) {
            return item == base.get() || (headwear() && item == Items.NETHERITE_HELMET);
        }

        public Component carrierLabel() {
            return headwear() ? Component.translatable("screen.b23_mmp.either_carrier", baseItemLabel(),
                    Component.translatable(Items.NETHERITE_HELMET.getDescriptionId())) : baseItemLabel();
        }

        public Component baseItemLabel() { return Component.translatable(base.get().getDescriptionId()); }

        public ItemStack previewStack() {
            ItemStack stack = new ItemStack(base.get());
            stack.set(DataComponents.CUSTOM_NAME, Component.literal(anvilName));
            return stack;
        }
    }

    private static final java.util.Map<String, Material> BY_NAME = java.util.Arrays.stream(Material.values())
            .collect(java.util.stream.Collectors.toUnmodifiableMap(material -> material.anvilName, material -> material));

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
        Material material = BY_NAME.get(name.getString());
        if (material == null || !material.accepts(stack.getItem())) return null;
        boolean shown = switch (context) {
            case GUI, GROUND, FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND,
                    THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND -> true;
            case HEAD -> material.headwear();
            default -> false;
        };
        return shown ? material.model : null;
    }
}
