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
    private record Entry(String name, int index) { }

    public record Row(String label, String source, String style, int depth, int materialIndex, int count,
                      boolean expanded) {
        public boolean group() { return materialIndex < 0; }
    }

    private final Map<String, Map<String, List<Entry>>> sources = new LinkedHashMap<>();
    private final Set<Key> expanded = new HashSet<>();
    private List<Row> visibleRows;

    public CatalogGroups(List<String> sourceNames, List<String> anvilNames) {
        if (sourceNames.size() != anvilNames.size()) throw new IllegalArgumentException("Catalog lists differ in size");
        for (int i = 0; i < sourceNames.size(); i++) {
            String source = sourceNames.get(i);
            String name = anvilNames.get(i);
            int variant = name.lastIndexOf(" [");
            String style = variant > 0 && name.endsWith("]") ? name.substring(0, variant) : name;
            sources.computeIfAbsent(source, ignored -> new LinkedHashMap<>())
                    .computeIfAbsent(style, ignored -> new ArrayList<>()).add(new Entry(name, i));
        }
        rebuild();
    }

    public List<Row> visibleRows() { return visibleRows; }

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
                rows.add(new Row(style, source, style, 1, -1, entries.size(), showVariants));
                if (showVariants) for (Entry entry : entries) {
                    rows.add(new Row(entry.name(), source, style, 2, entry.index(), 0, false));
                }
            }
        }
        visibleRows = List.copyOf(rows);
    }
}
