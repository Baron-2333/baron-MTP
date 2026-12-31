package b23.mmp.client;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.random.RandomGenerator;

class PreviewOutfitTest {
    public static void main(String[] args) throws Exception {
        Class<?> type = Class.forName("b23.mmp.client.PreviewOutfit");
        var outfit = type.getConstructor(Map.class).newInstance(Map.of("head", List.of("hat1", "hat2"), "hand", List.of("knife")));
        var select = type.getMethod("select", Object.class, Object.class);
        var get = type.getMethod("get", Object.class);
        check(get.invoke(outfit, "head") == null, "on opening keep actual equipment");
        select.invoke(outfit, "head", "hat1");
        select.invoke(outfit, "hand", "knife");
        check(get.invoke(outfit, "head") == null && "knife".equals(get.invoke(outfit, "hand")),
                "selecting a held item restores the real helmet");
        var randomize = type.getMethod("randomize", Object.class, RandomGenerator.class);
        randomize.invoke(outfit, "head", new Random(1));
        var first = get.invoke(outfit, "head");
        check(first != null && get.invoke(outfit, "hand") == null, "head random restores the real hand");
        randomize.invoke(outfit, "head", new Random(1));
        check(!first.equals(get.invoke(outfit, "head")) && get.invoke(outfit, "hand") == null, "reroll only the requested slot");
        select.invoke(outfit, "feet", "knife");
        check(get.invoke(outfit, "feet") == null, "items cannot cross categories");
        randomize.invoke(outfit, "chest", new Random(1));
        check(get.invoke(outfit, "head") == null && get.invoke(outfit, "chest") == null, "empty page restores baseline");
        randomize.invoke(outfit, "hand", new Random(1));
        check("knife".equals(get.invoke(outfit, "hand")) && get.invoke(outfit, "head") == null, "single candidate stays confined to its slot");
        System.out.println("PreviewOutfitTest: one override only, same-slot random, empty resets and invalid slots passed");
    }
    private static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); }
}
