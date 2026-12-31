package b23.mmp;

import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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

    public static final class Material {
        public static final Material WITCH_HAT = new Material("witch_hat", "女巫帽", "Witch Hat", "Trickster", () -> Items.DIAMOND_HELMET);
        public static final Material IRON_KNIFE = new Material("iron_knife", "铁刀", "Iron Knife", "Farmer’s Delight", () -> Items.IRON_SWORD);
        public static final Material ART_BUNNY_HOPPERS = new Material("artifacts/bunny_hoppers", "跃兔鞋", "Bunny Hoppers", Category.FEET);
        public static final Material ART_NOVELTY_DRINKING_HAT = new Material("artifacts/novelty_drinking_hat", "新型饮水帽", "Novelty Drinking Hat", Category.HEAD);

        private static final java.util.List<Material> BUILTINS = java.util.List.of(
                WITCH_HAT,
                IRON_KNIFE,
                new Material("more_hats/archedcrown", "Archedcrown"),
                new Material("more_hats/banana", "Banana"),
                new Material("more_hats/beanieblack", "Beanie [black]"),
                new Material("more_hats/beanieblue", "Beanie [blue]"),
                new Material("more_hats/beaniegray", "Beanie [gray]"),
                new Material("more_hats/beaniegreen", "Beanie [green]"),
                new Material("more_hats/beaniered", "Beanie [red]"),
                new Material("more_hats/bunnymask", "Bunnymask"),
                new Material("more_hats/capblack", "Cap [black]"),
                new Material("more_hats/capblue", "Cap [blue]"),
                new Material("more_hats/capred", "Cap [red]"),
                new Material("more_hats/capwhite", "Cap [white]"),
                new Material("more_hats/chefhatblack", "Chefhat [black]"),
                new Material("more_hats/chefhatwhite", "Chefhat [white]"),
                new Material("more_hats/christmashatblue", "Christmashat [blue]"),
                new Material("more_hats/christmashatgreen", "Christmashat [green]"),
                new Material("more_hats/christmashatred", "Christmashat [red]"),
                new Material("more_hats/cigarette", "Cigarette [1]"),
                new Material("more_hats/cigarette2", "Cigarette [2]"),
                new Material("more_hats/cigarette3", "Cigarette [3]"),
                new Material("more_hats/cowboyhatblack", "Cowboyhat [black]"),
                new Material("more_hats/cowboyhatbrown", "Cowboyhat [brown]"),
                new Material("more_hats/crowngold", "Crown [gold]"),
                new Material("more_hats/crownsilver", "Crown [silver]"),
                new Material("more_hats/deerantlers", "Deerantlers"),
                new Material("more_hats/divingmask", "Divingmask [1]"),
                new Material("more_hats/divingmask2", "Divingmask [2]"),
                new Material("more_hats/divingmask3", "Divingmask [3]"),
                new Material("more_hats/dwarfface", "Dwarfface [1]"),
                new Material("more_hats/dwarfface2", "Dwarfface [2]"),
                new Material("more_hats/dwarfface3", "Dwarfface [3]"),
                new Material("more_hats/ghost", "Ghost"),
                new Material("more_hats/grouchoglasses", "Grouchoglasses [1]"),
                new Material("more_hats/grouchoglasses2", "Grouchoglasses [2]"),
                new Material("more_hats/grouchoglasses3", "Grouchoglasses [3]"),
                new Material("more_hats/haloofthesun", "Haloofthesun"),
                new Material("more_hats/hotdog", "Hotdog"),
                new Material("more_hats/imphorns", "Imphorns"),
                new Material("more_hats/jesterhat", "Jesterhat"),
                new Material("more_hats/knighthelmet", "Knighthelmet"),
                new Material("more_hats/maniacmask", "Maniacmask"),
                new Material("more_hats/minerhatred", "Minerhat [red]"),
                new Material("more_hats/minerhatwhite", "Minerhat [white]"),
                new Material("more_hats/minerhatyellow", "Minerhat [yellow]"),
                new Material("more_hats/nutcrackerhat", "Nutcrackerhat"),
                new Material("more_hats/scarfbrown", "Scarf [brown]"),
                new Material("more_hats/scarfgray", "Scarf [gray]"),
                new Material("more_hats/scarfgreen", "Scarf [green]"),
                new Material("more_hats/scarfpink", "Scarf [pink]"),
                new Material("more_hats/scarfpurple", "Scarf [purple]"),
                new Material("more_hats/sombreroblue", "Sombrero [blue]"),
                new Material("more_hats/sombreropurple", "Sombrero [purple]"),
                new Material("more_hats/sombrerored", "Sombrero [red]"),
                new Material("more_hats/strawhatblue", "Strawhat [blue]"),
                new Material("more_hats/strawhatpurple", "Strawhat [purple]"),
                new Material("more_hats/strawhatred", "Strawhat [red]"),
                new Material("more_hats/strawhatwhite", "Strawhat [white]"),
                new Material("more_hats/sunglasses", "Sunglasses [1]"),
                new Material("more_hats/sunglasses2", "Sunglasses [2]"),
                new Material("more_hats/sunglasses3", "Sunglasses [3]"),
                new Material("more_hats/tophatdark", "Tophat [dark]"),
                new Material("more_hats/tophat", "Tophat [red]"),
                new Material("more_hats/trafficcone", "Trafficcone"),
                new Material("more_hats/trashlid", "Trashlid"),
                new Material("more_hats/tv", "Tv"),
                new Material("more_hats/ushankabrown", "Ushanka [brown]"),
                new Material("more_hats/ushankagray", "Ushanka [gray]"),
                new Material("more_hats/ushankagreen", "Ushanka [green]"),
                new Material("more_hats/ushankapink", "Ushanka [pink]"),
                new Material("more_hats/witchhatgray", "Witchhat [gray]"),
                new Material("more_hats/witchhatgreen", "Witchhat [green]"),
                new Material("more_hats/witchhatpurple", "Witchhat [purple]"),
                new Material("more_hats/wolfearsblue", "Wolfears [blue]"),
                new Material("more_hats/wolfearsgray", "Wolfears [gray]"),
                new Material("more_hats/wolfearsorange", "Wolfears [orange]"),
                new Material("more_hats/wolfearswhite", "Wolfears [white]"),
                ART_BUNNY_HOPPERS,
                new Material("artifacts/snorkel", "通气管", "Snorkel", Category.HEAD),
                new Material("artifacts/night_vision_goggles", "夜视仪", "Night Vision Goggles", Category.HEAD),
                new Material("artifacts/plastic_drinking_hat", "塑料饮水帽", "Plastic Drinking Hat", Category.HEAD),
                ART_NOVELTY_DRINKING_HAT,
                new Material("artifacts/villager_hat", "村民草帽", "Villager Hat", Category.HEAD),
                new Material("artifacts/superstitious_hat", "迷信之帽", "Superstitious Hat", Category.HEAD),
                new Material("artifacts/anglers_hat", "钓鱼佬帽", "Angler's Hat", Category.HEAD),
                new Material("artifacts/cowboy_hat", "牛仔帽", "Cowboy Hat", Category.HEAD));

        public static Material[] values() { return Catalog.ALL.toArray(Material[]::new); }

        public final Identifier model;
        public final String anvilName;
        public final String englishName;
        public final String source;
        private final Supplier<Item> base;
        private final Category category;
        private final List<String> aliases;

        Material(String model, String anvilName, String englishName, String source, Supplier<Item> base) {
            this(model, anvilName, englishName, source, base,
                    source.equals("Farmer’s Delight") ? Category.HAND : Category.HEAD);
        }

        Material(String model, String anvilName, String englishName, Category category) {
            this(model, anvilName, englishName, "Artifacts", category == Category.FEET ? () -> Items.DIAMOND_BOOTS
                    : () -> Items.DIAMOND_HELMET, category);
        }

        private Material(String model, String anvilName, String englishName, String source, Supplier<Item> base,
                         Category category) {
            this(model, anvilName, englishName, source, base, category, List.of());
        }

        private Material(String model, String anvilName, String englishName, String source, Supplier<Item> base,
                         Category category, List<String> aliases) {
            this.model = Identifier.fromNamespaceAndPath("b23_mmp", model);
            this.anvilName = anvilName;
            this.englishName = englishName;
            this.source = source;
            this.base = base;
            this.category = category;
            this.aliases = List.copyOf(aliases);
        }

        Material(String model, String exactName) {
            this(model, exactName, exactName, "More Hats", () -> Items.DIAMOND_HELMET);
        }

        public Category category() { return category; }

        public boolean armorMesh() { return source.equals("Artifacts"); }

        public Item baseItem() { return base.get(); }

        public List<String> anvilNames() {
            var names = new ArrayList<String>();
            names.add(anvilName);
            if (armorMesh()) names.add(englishName);
            if (this == ART_NOVELTY_DRINKING_HAT) names.add("新颖饮水帽");
            names.addAll(aliases);
            return List.copyOf(names);
        }

        private Item alternative() {
            return switch (category) {
                case HEAD -> Items.NETHERITE_HELMET;
                case FEET -> Items.NETHERITE_BOOTS;
                default -> null;
            };
        }

        public boolean headwear() { return category() == Category.HEAD; }

        public boolean accepts(Item item) {
            return item == base.get() || item == alternative();
        }

        public Component carrierLabel() {
            Item alternate = alternative();
            return alternate == null ? baseItemLabel() : Component.translatable("screen.b23_mmp.either_carrier",
                    baseItemLabel(), Component.translatable(alternate.getDescriptionId()));
        }

        public Component baseItemLabel() { return Component.translatable(base.get().getDescriptionId()); }

        public ItemStack previewStack() {
            ItemStack stack = new ItemStack(base.get());
            stack.set(DataComponents.CUSTOM_NAME, Component.literal(anvilName));
            return stack;
        }
    }

    private record NameKey(Item carrier, String name) { }

    private static final class Catalog {
        private static final List<Material> ALL = load();
        private static final Map<NameKey, Material> BY_NAME = index();

        private static List<Material> load() {
            var materials = new ArrayList<>(Material.BUILTINS);
            var stream = Appearance.class.getResourceAsStream("/b23_mmp/moredeco.jsonl");
            if (stream == null) throw new IllegalStateException("Missing bundled MoreDeco catalog");
            try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                for (String line; (line = reader.readLine()) != null;) {
                    var data = JsonParser.parseString(line).getAsJsonObject();
                    String id = data.get("id").getAsString();
                    if (!"diamond_helmet".equals(data.get("carrier").getAsString())
                            || !id.startsWith("moredeco/carved_pumpkin_")) {
                        throw new IllegalStateException("MoreDeco catalog must contain wearable head models only: " + id);
                    }
                    var names = new ArrayList<String>();
                    data.getAsJsonArray("names").forEach(name -> names.add(name.getAsString()));
                    String primary = names.removeFirst();
                    materials.add(new Material(id, primary, primary, "MoreDeco", () -> Items.DIAMOND_HELMET,
                            Category.HEAD, names));
                }
            } catch (IOException e) {
                throw new IllegalStateException("Cannot read bundled MoreDeco catalog", e);
            }
            return List.copyOf(materials);
        }

        private static Map<NameKey, Material> index() {
            var map = new HashMap<NameKey, Material>();
            for (var material : ALL) {
                for (String name : material.anvilNames()) {
                    put(map, new NameKey(material.baseItem(), name), material);
                    var alternate = material.alternative();
                    if (alternate != null) put(map, new NameKey(alternate, name), material);
                }
            }
            return Map.copyOf(map);
        }

        private static void put(Map<NameKey, Material> map, NameKey key, Material material) {
            var previous = map.putIfAbsent(key, material);
            if (previous != null && previous != material) throw new IllegalStateException("Conflicting appearance: " + key);
        }
    }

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

    public static Material materialFor(ItemStack stack) {
        if (stack.isEmpty()) return null;
        Component name = stack.get(DataComponents.CUSTOM_NAME);
        if (name == null) return null;
        return Catalog.BY_NAME.get(new NameKey(stack.getItem(), name.getString()));
    }

    public static Identifier modelFor(ItemStack stack, ItemDisplayContext context) {
        Material material = materialFor(stack);
        if (material == null) return null;
        boolean shown = switch (context) {
            case GUI, GROUND, FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND,
                    THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND -> true;
            case HEAD -> material.headwear() && !material.armorMesh();
            default -> false;
        };
        return shown ? material.model : null;
    }
}
