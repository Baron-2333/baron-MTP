package b23.mmp.client;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Keeps presentation folding separate from the material names used in the anvil. */
public final class CatalogGroups {
    private record Key(String source, String style) { }
    private record Entry(String name, int index, String color) { }
    record Style(String title, String color) { }

    // Use specific upstream model families, never a broad name such as ‘mask’ or ‘hat’.
    private static final Map<String, String> DECO_FAMILIES = Map.ofEntries(
            Map.entry("vyunki_", "Convolvulus"),
            Map.entry("o4ku_black_glasses_", "Cool black sunglasses"),
            Map.entry("o4ku_cinema_glasses_", "Movie glasses"),
            Map.entry("o4ku_cool_glasses_", "Sexy sunglasses"),
            Map.entry("o4ku_copper_monocle_", "Copper monocle"),
            Map.entry("o4ku_gold_monocle_", "Gold monocle"),
            Map.entry("o4ku_green_glasses_", "Green glasses purpose"),
            Map.entry("o4ku_simple_monocle_", "Simplified monocle"),
            Map.entry("cylinder_", "Top hats"),
            Map.entry("mask_blue_", "Blue Mask"),
            Map.entry("mask_gradient_", "Gradient mask"),
            Map.entry("mask_lutatto_", "Lutatto Mask"),
            Map.entry("mask_paper_pocet_", "Bag on the head"),
            Map.entry("pirats_capitan_", "Captain's tricorn"),
            Map.entry("winter_sharf_", "Winter scarves"),
            Map.entry("reference_baiarslii_hat_", "Boyarsky's hat"));

    static Style styleFor(String source, String name, String model) {
        String prefix = "moredeco/carved_pumpkin_";
        if (source.equals("MoreDeco") && model.startsWith(prefix)) {
            String id = model.substring(prefix.length());
            var words = name.split(" ", 2);
            String color = switch (words[0]) {
                case "Blue", "Green", "Gray", "Orange", "Purple", "Red", "White", "Yellow" -> words[0];
                default -> "";
            };
            if (id.startsWith("water_mask_water_mask_")) return new Style("Underwater mask", color);
            if (id.startsWith("povazka_")) return new Style("Armband", color);
            if (id.startsWith("winter_shapka_")) return new Style("Winter hat", color);
            if (id.startsWith("mental_")) return new Style("Waves", color);
            if (id.startsWith("fruit_shoot_")) {
                String variant = id.substring("fruit_shoot_".length());
                if (variant.startsWith("fruit_shoot")) return new Style("Fruit Shoot", "Red");
                if (variant.startsWith("green_fruit_shoot")) return new Style("Fruit Shoot", "Green");
            }
            for (var family : DECO_FAMILIES.entrySet()) {
                if (id.startsWith(family.getKey())) return new Style(family.getValue(), "");
            }
        }
        int variant = name.lastIndexOf(" [");
        String style = variant > 0 && name.endsWith("]") ? name.substring(0, variant) : name;
        return new Style(style, CatalogSearch.colorKey(name));
    }

    public record Row(String label, String source, String style, int depth, int materialIndex, int count,
                      boolean expanded, int coverIndex, int colorCount) {
        private Row(String label, String source, String style, int depth, int materialIndex, int count, boolean expanded) {
            this(label, source, style, depth, materialIndex, count, expanded, -1, 0);
        }

        public boolean group() { return materialIndex < 0; }
    }

    private final Map<String, Map<String, List<Entry>>> sources = new LinkedHashMap<>();
    private final Set<Key> expanded = new HashSet<>();
    private List<Row> visibleRows;

    public CatalogGroups(List<String> sourceNames, List<String> anvilNames) {
        this(sourceNames, anvilNames, java.util.Collections.nCopies(anvilNames.size(), ""));
    }

    public CatalogGroups(List<String> sourceNames, List<String> anvilNames, List<String> modelIds) {
        if (sourceNames.size() != anvilNames.size() || modelIds.size() != anvilNames.size()) {
            throw new IllegalArgumentException("Catalog lists differ in size");
        }
        for (int i = 0; i < sourceNames.size(); i++) {
            String source = sourceNames.get(i);
            String name = anvilNames.get(i);
            var style = styleFor(source, name, modelIds.get(i));
            sources.computeIfAbsent(source, ignored -> new LinkedHashMap<>())
                    .computeIfAbsent(style.title(), ignored -> new ArrayList<>()).add(new Entry(name, i, style.color()));
        }
        rebuild();
    }

    public List<Row> visibleRows() { return visibleRows; }

    public static String heading(String style, boolean chinese) {
        return chinese ? CatalogSearch.styleTitle(style) : style;
    }

    public List<Row> filter(java.util.function.IntPredicate matches) {
        var hits = new ArrayList<Row>();
        sources.forEach((source, styles) -> styles.forEach((style, entries) -> {
            for (Entry entry : entries) if (matches.test(entry.index())) {
                hits.add(new Row(entry.name(), source, style, 1, entry.index(), 0, false));
            }
        }));
        return List.copyOf(hits);
    }

    public String compactLabel(int index, int pageStart, String name) {
        Row row = visibleRows.get(index);
        if (row.depth() != 2 || !name.startsWith(row.style() + " [") || !name.endsWith("]")) return name;
        for (int i = index - 1; i >= pageStart; i--) {
            Row before = visibleRows.get(i);
            if (before.depth() == 2) continue;
            if (before.group() && before.depth() == 1 && row.source().equals(before.source())
                    && row.style().equals(before.style())) return name.substring(row.style().length() + 1);
            break;
        }
        return name;
    }

    public void toggle(int index) {
        if (index < 0 || index >= visibleRows.size()) return;
        Row row = visibleRows.get(index);
        if (!row.group()) return;
        Key key = new Key(row.source(), row.style());
        if (!expanded.remove(key)) expanded.add(key);
        rebuild();
    }

    private void rebuild() {
        var rows = new ArrayList<Row>();
        for (var sourceGroup : sources.entrySet()) {
            String source = sourceGroup.getKey();
            var styles = sourceGroup.getValue();
            boolean showStyles = expanded.contains(new Key(source, null));
            int count = styles.values().stream().mapToInt(List::size).sum();
            rows.add(new Row(source, source, null, 0, -1, count, showStyles));
            if (!showStyles) continue;
            for (var styleGroup : styles.entrySet()) {
                String style = styleGroup.getKey();
                List<Entry> entries = styleGroup.getValue();
                if (entries.size() == 1) {
                    Entry entry = entries.getFirst();
                    rows.add(new Row(entry.name(), source, style, 1, entry.index(), 0, false));
                    continue;
                }
                boolean showVariants = expanded.contains(new Key(source, style));
                int colors = (int)entries.stream().map(Entry::color).filter(key -> !key.isEmpty()).distinct().count();
                boolean colorGroup = colors > 1 && entries.stream().noneMatch(entry -> entry.color().isEmpty());
                rows.add(new Row(style, source, style, 1, -1, entries.size(), showVariants,
                        colorGroup ? entries.getFirst().index() : -1, colorGroup ? colors : 0));
                if (showVariants) for (Entry entry : entries) {
                    rows.add(new Row(entry.name(), source, style, 2, entry.index(), 0, false));
                }
            }
        }
        visibleRows = List.copyOf(rows);
    }
}
