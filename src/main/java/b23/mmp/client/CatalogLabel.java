package b23.mmp.client;

import java.util.function.ToIntFunction;

/** Width-aware display only; never use the returned text as an item name. */
public final class CatalogLabel {
    private static final String ELLIPSIS = "…";

    private CatalogLabel() { }

    public record Fitted(String text, float scale) { }

    public static Fitted fitComplete(String preferred, String exact, int room, ToIntFunction<String> width) {
        if (room <= 0) return new Fitted("", 1f);
        if (width.applyAsInt(preferred) <= room) return new Fitted(preferred, 1f);
        return new Fitted(exact, Math.min(1f, room / (float)Math.max(1, width.applyAsInt(exact))));
    }

    public static String fit(String preferred, String exact, int room, ToIntFunction<String> width) {
        if (room <= 0) return "";
        if (width.applyAsInt(preferred) <= room) return preferred;
        if (width.applyAsInt(exact) <= room) return exact;
        int variant = exact.lastIndexOf(" [");
        boolean hasVariant = variant > 0 && exact.endsWith("]");
        String prefix = hasVariant ? exact.substring(0, variant) : exact;
        String tail = hasVariant ? ELLIPSIS + exact.substring(variant) : ELLIPSIS;
        if (width.applyAsInt(tail) > room) {
            if (hasVariant) {
                String suffix = exact.substring(variant + 1);
                if (width.applyAsInt(suffix) <= room) return suffix;
            }
            return width.applyAsInt(ELLIPSIS) <= room ? ELLIPSIS : "";
        }
        int end = prefix.length();
        while (end > 0) {
            String candidate = prefix.substring(0, end).stripTrailing() + tail;
            if (width.applyAsInt(candidate) <= room) return candidate;
            end = prefix.offsetByCodePoints(end, -1);
        }
        return tail;
    }
}
