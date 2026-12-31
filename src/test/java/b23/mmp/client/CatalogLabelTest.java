package b23.mmp.client;

import java.util.function.ToIntFunction;

class CatalogLabelTest {
    public static void main(String[] args) throws Exception {
        Class<?> type;
        try { type = Class.forName("b23.mmp.client.CatalogLabel"); }
        catch (ClassNotFoundException e) {
            throw new AssertionError("Truncating long names must not hide color or height variants", e);
        }
        var fit = type.getMethod("fit", String.class, String.class, int.class, ToIntFunction.class);
        ToIntFunction<String> width = text -> text.codePointCount(0, text.length()) * 6;
        var exact = "Grouchoglasses [3]";
        var prefixed = "Name: " + exact;
        check(fit.invoke(null, prefixed, exact, 180, width).equals(prefixed), "keep explanatory prefix when it fits");
        check(fit.invoke(null, prefixed, exact, 110, width).equals(exact), "drop prefix before cutting name");
        String compact = (String) fit.invoke(null, prefixed, exact, 66, width);
        check(compact.endsWith("… [3]") && width.applyAsInt(compact) <= 66, "keep the exact suffix");
        String second = (String) fit.invoke(null, "· Grouchoglasses [1]", "Grouchoglasses [1]", 66, width);
        check(second.endsWith("… [1]") && !compact.equals(second), "variants stay distinct");
        var red = (String) fit.invoke(null, "· Beanie [red]", "Beanie [red]", 55, width);
        var blue = (String) fit.invoke(null, "· Beanie [blue]", "Beanie [blue]", 55, width);
        check(red.endsWith("[red]") && blue.endsWith("[blue]"), "keep color suffixes");
        var ordinary = (String) fit.invoke(null, "Name: Knighthelmet", "Knighthelmet", 42, width);
        check(ordinary.endsWith("…") && width.applyAsInt(ordinary) <= 42, "ordinary truncation is visible");
        check(fit.invoke(null, prefixed, exact, 24, width).equals("[3]"), "suffix itself takes priority");
        check(fit.invoke(null, prefixed, exact, 0, width).equals(""), "no overflow at zero width");
        var fitComplete = type.getMethod("fitComplete", String.class, String.class, int.class, ToIntFunction.class);
        for (String suffix : new String[]{"[brown]", "[green]", "[purple]"}) {
            Object fitted = fitComplete.invoke(null, "· Scarf " + suffix, suffix, 34, width);
            verifyComplete(fitted, suffix, 34, width);
        }
        Object carrier = fitComplete.invoke(null, "Use: Diamond Helmet", "Diamond Helmet", 76, width);
        verifyComplete(carrier, "Diamond Helmet", 76, width);
        System.out.println("CatalogLabelTest: complete compact carrier, variants, width and prefix fallback passed");
    }

    private static void verifyComplete(Object fitted, String exact, int room, ToIntFunction<String> width) throws Exception {
        String text = (String) fitted.getClass().getMethod("text").invoke(fitted);
        float scale = (float) fitted.getClass().getMethod("scale").invoke(fitted);
        check(text.equals(exact) && scale > 0 && scale <= 1 && width.applyAsInt(text) * scale <= room + .001f,
                "entire " + exact + " must remain visible");
    }

    private static void check(boolean ok, String why) {
        if (!ok) throw new AssertionError(why);
    }
}
