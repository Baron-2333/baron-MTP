package b23.mmp.client;

import java.util.List;

class CatalogSearchTest {
    public static void main(String[] args) throws Exception {
        var type = Class.forName("b23.mmp.client.CatalogSearch");
        var ctor = type.getConstructor(String.class, String.class, String.class, String.class);
        var matches = type.getMethod("matches", String.class);
        var crown = ctor.newInstance("more_hats/crowngold", "Crown [gold]", "More Hats", "钻石头盔 Diamond Helmet 下界合金头盔 Netherite Helmet");
        for (String query : List.of("下界合金", "netherite", "xiajiehejin", "皇冠", "金色", "huangguan", "hg", "皇冠 gold", "ＣＲＯＷＮ　［ＧＯＬＤ］", "钻石 helmet", "more hats", "[gold]"))
            check((boolean)matches.invoke(crown, query), "must match " + query);
        check(!(boolean)matches.invoke(crown, "皇冠 blue"), "terms must match the same variant");
        var green = ctor.newInstance("more_hats/scarfgreen", "Scarf [green]", "More Hats", "钻石头盔 Diamond Helmet");
        for (String query : List.of("绿色围巾", "lvse", "lüse", "luse", "lu:se", "lswj"))
            check((boolean)matches.invoke(green, query), "pinyin and initials " + query);
        var witch = ctor.newInstance("witch_hat", "女巫帽", "Trickster", "钻石头盔 Diamond Helmet");
        var purpleWitch = ctor.newInstance("more_hats/witchhatpurple", "Witchhat [purple]", "More Hats", "钻石头盔 Diamond Helmet");
        for (String query : List.of("nüwumao", "nvwumao", "nu:wumao", "nuwumao", "女巫帽", "nwm")) {
            check((boolean)matches.invoke(witch, query), "Trickster Witch Hat must match " + query);
            check((boolean)matches.invoke(purpleWitch, query), "More Hats Witchhat must match " + query);
        }
        var knife = ctor.newInstance("iron_knife", "铁刀", "Farmer’s Delight", "铁剑 Iron Sword");
        check((boolean)matches.invoke(knife, "iron knife") && (boolean)matches.invoke(knife, "td"), "legacy iron knife bilingual");
        var groups = new CatalogGroups(List.of("More Hats", "More Hats"), List.of("Crown [gold]", "Scarf [green]"));
        groups.toggle(0);
        var filter = CatalogGroups.class.getMethod("filter", java.util.function.IntPredicate.class);
        @SuppressWarnings("unchecked") var rows = (List<CatalogGroups.Row>)filter.invoke(groups, (java.util.function.IntPredicate) i -> i == 1);
        check(rows.size() == 1 && rows.getFirst().materialIndex() == 1 && !rows.getFirst().group(), "matches are immediately selectable with original index");
        check(groups.visibleRows().size() == 3, "search does not mutate folding state");
        System.out.println("CatalogSearchTest: Chinese, English, mixed/fullwidth, pinyin, initials and exact filtered rows passed");
    }
    private static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
