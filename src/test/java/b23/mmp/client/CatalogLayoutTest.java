package b23.mmp.client;

import java.lang.reflect.Method;

class CatalogLayoutTest {
    public static void main(String[] args) throws Exception {
        Class<?> type;
        try { type = Class.forName("b23.mmp.client.CatalogLayout"); }
        catch (ClassNotFoundException e) {
            int legacyPreview = Math.min(252, 120 - 12) - 48 - 58;
            throw new AssertionError("160x120 GUI must keep a visible preview; previous height was " + legacyPreview, e);
        }
        Method create = type.getMethod("create", int.class, int.class);
        for (int[] size : new int[][]{{160,120},{160,140},{220,130},{280,175},{320,150},{320,240},{854,480}}) {
            Object layout = create.invoke(null, size[0], size[1]);
            Box preview = box(layout, "preview");
            Box zoomHint;
            try { zoomHint = box(layout, "zoomHint"); }
            catch (NoSuchMethodException e) { throw new AssertionError("Every layout needs a dedicated zoom hint", e); }
            check(zoomHint.w >= 66 && zoomHint.h >= 9 && zoomHint.y + zoomHint.h <= preview.y,
                    "wheel hint must fit above preview", size);
            Box copy = box(layout, "copy"), reset = box(layout, "reset"), done = box(layout, "done");
            Box first = box(layout, "row", 0), second = box(layout, "row", 1);
            check(preview.w >= 36 && preview.h >= 34, "preview too small", size);
            Box[] all = {preview, zoomHint, copy, reset, done, first, second};
            for (int i = 0; i < all.length; i++) {
                Box a = all[i];
                check(a.x >= 0 && a.y >= 0 && a.w >= 18 && a.h >= (a == zoomHint ? 9 : 16)
                      && a.x + a.w <= size[0] && a.y + a.h <= size[1], "out of bounds: " + a, size);
                for (int j = i + 1; j < all.length; j++)
                    check(!a.intersects(all[j]), "overlap: " + a + " / " + all[j], size);
            }
        }
        System.out.println("CatalogLayoutTest: preview, rows and controls fit at seven GUI sizes");
    }

    private static Box box(Object layout, String name, int... slot) throws Exception {
        Object r = slot.length == 0 ? layout.getClass().getMethod(name).invoke(layout)
                : layout.getClass().getMethod(name, int.class).invoke(layout, slot[0]);
        Class<?> t = r.getClass();
        return new Box((int)t.getMethod("x").invoke(r), (int)t.getMethod("y").invoke(r),
                (int)t.getMethod("w").invoke(r), (int)t.getMethod("h").invoke(r));
    }

    private static void check(boolean ok, String message, int[] size) {
        if (!ok) throw new AssertionError(size[0] + "x" + size[1] + ": " + message);
    }

    record Box(int x, int y, int w, int h) {
        boolean intersects(Box b) { return x < b.x + b.w && x+w > b.x && y < b.y+b.h && y+h > b.y; }
    }
}
