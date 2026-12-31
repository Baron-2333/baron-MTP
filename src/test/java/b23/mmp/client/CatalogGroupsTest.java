package b23.mmp.client;

import java.util.List;

class CatalogGroupsTest {
    public static void main(String[] args) throws Exception {
        Class<?> type;
        try { type = Class.forName("b23.mmp.client.CatalogGroups"); }
        catch (ClassNotFoundException e) { throw new AssertionError("Catalog needs collapsed sources and styles", e); }
        var c = type.getConstructor(List.class, List.class);
        Object groups = c.newInstance(List.of("Trickster", "More Hats", "More Hats", "More Hats", "Other", "Other"),
                List.of("女巫帽", "Beanie [black]", "Beanie [blue]", "Knighthelmet", "Beanie [purple]", "Beanie [red]"));
        var visible = type.getMethod("visibleRows");
        var toggle = type.getMethod("toggle", int.class);
        check(read(visible.invoke(groups)).equals(List.of("Trickster", "More Hats", "Other")), "sources default collapsed");
        toggle.invoke(groups, 1);
        check(read(visible.invoke(groups)).equals(List.of("Trickster", "More Hats", "Beanie", "Knighthelmet", "Other")),
                "variants default collapsed under source");
        toggle.invoke(groups, 2);
        var rows = (List<?>)visible.invoke(groups);
        check(read(rows).equals(List.of("Trickster", "More Hats", "Beanie", "Beanie [black]", "Beanie [blue]", "Knighthelmet", "Other")),
                "only the requested style expands");
        Object leaf = rows.get(4);
        check((int)leaf.getClass().getMethod("materialIndex").invoke(leaf) == 2, "exact item index is preserved");
        var variantLabel = type.getMethod("compactLabel", int.class, int.class, String.class);
        check(variantLabel.invoke(groups, 3, 2, "Beanie [black]").equals("[black]"),
                "same-page header supplies the style context");
        check(variantLabel.invoke(groups, 4, 4, "Beanie [blue]").equals("Beanie [blue]"),
                "continuation page needs the complete variant label");
        var styles = c.newInstance(List.of("More Hats", "More Hats", "More Hats", "More Hats", "More Hats", "More Hats"),
                List.of("Divingmask [1]", "Divingmask [2]", "Divingmask [3]", "Dwarfface [1]", "Dwarfface [2]", "Dwarfface [3]"));
        toggle.invoke(styles, 0);
        toggle.invoke(styles, 1);
        toggle.invoke(styles, 5);
        check(variantLabel.invoke(styles, 3, 3, "Divingmask [2]").equals("Divingmask [2]")
                && variantLabel.invoke(styles, 7, 7, "Dwarfface [2]").equals("Dwarfface [2]"),
                "identical suffixes from different styles remain distinguishable on continuation pages");
        toggle.invoke(groups, 1);
        check(read(visible.invoke(groups)).equals(List.of("Trickster", "More Hats", "Other")), "collapse hides style and children");
        toggle.invoke(groups, 2);
        check(read(visible.invoke(groups)).equals(List.of("Trickster", "More Hats", "Other", "Beanie")), "same style in another source stays independent");
        var colors = c.newInstance(List.of("More Hats", "More Hats", "More Hats", "More Hats", "More Hats"),
                List.of("Minerhat [red]", "Minerhat [white]", "Minerhat [yellow]", "Divingmask [1]", "Divingmask [2]"));
        toggle.invoke(colors, 0);
        var colorRows = (List<?>)visible.invoke(colors);
        Object cover = colorRows.get(1), numeric = colorRows.get(2);
        var coverIndex = cover.getClass().getMethod("coverIndex");
        var colorCount = cover.getClass().getMethod("colorCount");
        check(coverIndex.invoke(cover).equals(0) && colorCount.invoke(cover).equals(3), "first color covers the three-color group");
        check(coverIndex.invoke(numeric).equals(-1) && colorCount.invoke(numeric).equals(0), "numbered variants are not colors");
        toggle.invoke(colors, 1);
        var expanded = (List<?>)visible.invoke(colors);
        check(coverIndex.invoke(expanded.get(1)).equals(0) && colorCount.invoke(expanded.get(1)).equals(3)
                && read(expanded).subList(2, 5).equals(List.of("Minerhat [red]", "Minerhat [white]", "Minerhat [yellow]")),
                "opening keeps the cover and exact color rows");
        var search = Class.forName("b23.mmp.client.CatalogSearch");
        check(search.getMethod("styleTitle", String.class).invoke(null, "Minerhat").equals("矿工头盔"), "localized miner heading");
        verifyMoreDeco(type);
        System.out.println("CatalogGroupsTest: default folding, independent variants, exact indexes and collapse passed");
    }

    private static void verifyMoreDeco(Class<?> type) throws Exception {
        List<String> names = List.of("Blue underwater mask 1", "Blue underwater mask 2",
                "Red underwater mask 1", "Cool black sunglasses 1", "Cool black sunglasses 2",
                "Blue Mask 1", "Halloween mask");
        String prefix = "moredeco/carved_pumpkin_";
        List<String> ids = List.of("water_mask_water_mask_b_water_mask_b_1", "water_mask_water_mask_b_water_mask_b_2",
                "water_mask_water_mask_r_water_mask_r_1", "o4ku_black_glasses_black_glasses_1",
                "o4ku_black_glasses_black_glasses_2", "mask_blue_blue_1", "mask_pwnight_halloween_mask")
                .stream().map(prefix::concat).toList();
        var groups = (CatalogGroups) type.getConstructor(List.class, List.class, List.class)
                .newInstance(java.util.Collections.nCopies(names.size(), "MoreDeco"), names, ids);
        check(read(groups.visibleRows()).equals(List.of("MoreDeco")), "MoreDeco source starts collapsed");
        groups.toggle(0);
        check(read(groups.visibleRows()).equals(List.of("MoreDeco", "Underwater mask", "Cool black sunglasses",
                "Blue Mask 1", "Halloween mask")), "group only genuine variants, not every mask");
        var mask = groups.visibleRows().get(1);
        check(mask.count() == 3 && mask.colorCount() == 2 && mask.coverIndex() == 0 && !mask.expanded(),
                "two heights of one color count once and first entry is the cover");
        var glasses = groups.visibleRows().get(2);
        check(glasses.count() == 2 && glasses.colorCount() == 0, "numbered glasses are not different colors");
        groups.toggle(1);
        check(read(groups.visibleRows()).subList(2, 5).equals(names.subList(0, 3)), "exact names survive expansion");
        check(groups.visibleRows().get(4).materialIndex() == 2 && groups.filter(i -> i == 2).getFirst().label().equals(names.get(2)),
                "selection and search retain original material and anvil name");
        groups.toggle(1);
        check(groups.visibleRows().size() == 5, "collapse removes only the group's leaves");
    }

    private static List<String> read(Object result) throws Exception {
        var names = new java.util.ArrayList<String>();
        for (Object row : (List<?>)result) names.add((String)row.getClass().getMethod("label").invoke(row));
        return names;
    }

    private static void check(boolean ok, String reason) {
        if (!ok) throw new AssertionError(reason);
    }
}
