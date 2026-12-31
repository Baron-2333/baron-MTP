package b23.mmp.client;

import java.util.List;
import java.util.Map;
import java.util.Random;

class PreviewOutfitTest {
    public static void main(String[] args) throws Exception {
        Class<?> c;
        try { c = Class.forName("b23.mmp.client.PreviewOutfit"); }
        catch (ClassNotFoundException e) { throw new AssertionError("Missing multi-slot random preview", e); }
        var outfit = c.getConstructor(Map.class).newInstance(Map.of("head", List.of("hat1", "hat2"), "hand", List.of("knife")));
        var select = c.getMethod("select", Object.class, Object.class);
        var get = c.getMethod("get", Object.class);
        var randomize = c.getMethod("randomize", java.util.random.RandomGenerator.class);
        select.invoke(outfit, "head", "hat1");
        select.invoke(outfit, "hand", "knife");
        check("hat1".equals(get.invoke(outfit, "head")), "hand selection keeps head item");
        randomize.invoke(outfit, new Random(1));
        check("hat2".equals(get.invoke(outfit, "head")), "randomize chooses an available alternate hat");
        check("knife".equals(get.invoke(outfit, "hand")) && get.invoke(outfit, "chest") == null, "single and empty slots");
        randomize.invoke(outfit, new Random(1));
        check("hat1".equals(get.invoke(outfit, "head")), "another click can visibly change an occupied slot");
        select.invoke(outfit, "feet", "knife");
        check(get.invoke(outfit, "feet") == null, "items cannot cross slot categories");
        System.out.println("PreviewOutfitTest: independent slots, alternates and empty categories passed");
    }
    private static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); }
}
