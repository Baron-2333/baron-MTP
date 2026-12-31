package b23.mmp.client;

import b23.mmp.Appearance.Material;
import b23.mmp.Appearance.Category;
import b23.mmp.client.artifacts.ArtifactWearables;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.Arrays;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import net.minecraft.world.phys.Vec3;

public final class MaterialCatalogScreen extends Screen {
    private static final int TEXT = 0xfff0f3f4;
    private static final int MUTED = 0xffb2bfca;
    private static final Material[] MATERIALS = Material.values();
    private static final Category[] CATEGORIES = Category.values();
    private final EnumMap<Category, List<Material>> options = new EnumMap<>(Category.class);
    private final EnumMap<Category, CatalogGroups> categoryGroups = new EnumMap<>(Category.class);
    private final CatalogRow[] tabs = new CatalogRow[CATEGORIES.length];
    private final PreviewOutfit<Category, Material> outfit;
    private Category category = Category.HEAD;
    private CatalogGroups groups;
    private Material selected;
    private CatalogRow[] rows;
    private final EnumMap<Category, List<CatalogSearch>> searchIndex = new EnumMap<>(Category.class);
    private List<CatalogGroups.Row> matches;
    private String query = "";
    private int scrollOffset;
    private final java.util.Map<Material, ItemStack> samples = new java.util.IdentityHashMap<>();
    private CatalogLayout layout;
    private boolean chinese;
    private final PreviewRotation rotation = new PreviewRotation();
    private Button copyButton;
    private int copyFeedbackTicks;

    private boolean inPreview(double x, double y) {
        return minecraft.player != null && layout.preview().contains(x, y);
    }

    public MaterialCatalogScreen() {
        super(Component.translatable("screen.b23_mmp.catalog"));
        for (Category key : CATEGORIES) {
            var list = Arrays.stream(MATERIALS).filter(material -> material.category() == key).toList();
            options.put(key, list);
            searchIndex.put(key, list.stream().map(material -> new CatalogSearch(material.model.getPath(),
                    material.anvilName, material.source,
                    switch (material.category()) {
                        case HEAD -> "钻石头盔 Diamond Helmet 下界合金头盔 Netherite Helmet";
                        case FEET -> "钻石靴子 Diamond Boots 下界合金靴子 Netherite Boots";
                        case HAND -> material == Material.IRON_KNIFE ? "铁剑 Iron Sword"
                                : material.baseItemLabel().getString() + " " + material.baseItem().getDescriptionId().replace('_', ' ');
                        default -> material.baseItemLabel().getString();
                    }, material.englishName.isEmpty() ? material.anvilName : material.englishName, material.anvilNames())).toList());
            categoryGroups.put(key, new CatalogGroups(list.stream().map(material -> material.source).toList(),
                    list.stream().map(material -> material.anvilName).toList(),
                    list.stream().map(material -> material.model.getPath()).toList()));
        }
        outfit = new PreviewOutfit<>(options);
        groups = categoryGroups.get(category);
        selected = outfit.get(category);
    }

    @Override protected void init() {
        chinese = minecraft.getLanguageManager().getSelected().startsWith("zh");
        layout = CatalogLayout.create(width, height);
        scrollOffset = layout.scrollRows(scrollOffset, 0, listedRows().size());
        for (Category key : CATEGORIES) {
            var tab = addRenderableWidget(new CatalogRow(layout.tab(key.ordinal()), ignored -> switchCategory(key)));
            var text = Component.translatable("slot.b23_mmp." + key.name().toLowerCase(Locale.ROOT));
            tab.updateLabel(text, text.getString(), text.getString());
            tabs[key.ordinal()] = tab;
        }
        rows = new CatalogRow[layout.rowCapacity()];
        for (int slot = 0; slot < rows.length; slot++) {
            int index = slot;
            rows[slot] = addRenderableWidget(new CatalogRow(layout.row(slot), ignored -> selectVisible(index)));
        }
        var bounds = layout.search();
        var searchLabel = Component.translatable("screen.b23_mmp.search");
        var search = new EditBox(font, bounds.x(), bounds.y(), bounds.w(), bounds.h(), searchLabel);
        search.setMaxLength(100);
        search.setHint(searchLabel);
        search.setValue(query);
        search.setResponder(this::searchChanged);
        addRenderableWidget(search);
        copyButton = addFooter(layout.copy(), copyLabel(), ignored -> copyName());
        copyButton.setTooltip(Tooltip.create(Component.translatable("button.b23_mmp.copy_name")));
        addFooter(layout.reset(), Component.translatable(layout.compact() ? "button.b23_mmp.reset_short" : "button.b23_mmp.reset_view"),
                ignored -> rotation.reset());
        var random = addRenderableWidget(new CatalogRow(layout.randomize(), ignored -> randomizeOutfit()));
        var randomLabel = Component.translatable("button.b23_mmp.random_outfit");
        random.updateLabel(randomLabel, randomLabel.getString(), randomLabel.getString());
        random.setTooltip(Tooltip.create(randomLabel));
        addFooter(layout.done(), Component.translatable("gui.done"), ignored -> onClose());
        rotation.cancelDrag();
        clearCopyFeedback();
        updateRows();
    }

    private void switchCategory(Category key) {
        if (category == key) return;
        category = key;
        groups = categoryGroups.get(key);
        outfit.clear();
        selected = null;
        scrollOffset = 0;
        refreshMatches();
        clearCopyFeedback();
        updateRows();
    }

    private void randomizeOutfit() {
        outfit.randomize(category, ThreadLocalRandom.current());
        selected = outfit.get(category);
        clearCopyFeedback();
        updateRows();
    }

    private Material materialAt(CatalogGroups.Row entry) {
        return options.get(category).get(entry.materialIndex());
    }

    private Button addFooter(CatalogLayout.Box box, Component label, Button.OnPress onPress) {
        return addRenderableWidget(Button.builder(label, onPress).bounds(box.x(), box.y(), box.w(), box.h()).build());
    }

    private Component copyLabel() {
        return Component.translatable(layout.compact() ? "button.b23_mmp.copy_short" : "button.b23_mmp.copy_name");
    }

    private List<CatalogGroups.Row> listedRows() { return matches == null ? groups.visibleRows() : matches; }

    private void refreshMatches() {
        var index = searchIndex.get(category);
        matches = CatalogSearch.normalize(query).isEmpty() ? null : groups.filter(i -> index.get(i).matches(query));
    }

    private void searchChanged(String value) {
        query = value;
        scrollOffset = 0;
        refreshMatches();
        updateRows();
    }

    private int indexOfRow(int slot) { return scrollOffset + slot; }

    private ItemStack sample(Material material) {
        return samples.computeIfAbsent(material, Material::previewStack);
    }

    private void selectVisible(int slot) {
        int index = indexOfRow(slot);
        if (index >= listedRows().size()) return;
        var entry = listedRows().get(index);
        if (entry.group()) {
            groups.toggle(index);
            scrollOffset = layout.scrollRows(scrollOffset, 0, listedRows().size());
        } else {
            selected = materialAt(entry);
            outfit.select(category, selected);
            clearCopyFeedback();
        }
        updateRows();
    }

    private void scrollList(int delta) {
        int target = layout.scrollRows(scrollOffset, delta, listedRows().size());
        if (target == scrollOffset) return;
        scrollOffset = target;
        updateRows();
    }

    private void updateRows() {
        for (int slot = 0; slot < rows.length; slot++) {
            int index = indexOfRow(slot);
            CatalogRow row = rows[slot];
            row.visible = row.active = index < listedRows().size();
            if (!row.visible) continue;
            var entry = listedRows().get(index);
            if (entry.group()) {
                row.groupArrow = entry.expanded() ? 1 : -1;
                String name = entry.depth() == 1 ? CatalogGroups.heading(entry.label(), chinese) : entry.label();
                Component title = entry.colorCount() == 0 ? Component.literal(name)
                        : Component.translatable("screen.b23_mmp.color_group", entry.colorCount(), name);
                var status = Component.translatable(entry.expanded() ? "screen.b23_mmp.expanded" : "screen.b23_mmp.collapsed", title);
                row.updateLabel(status, title.getString(), title.getString());
                row.setTooltip(Tooltip.create(status));
            } else {
                row.groupArrow = 0;
                Material material = materialAt(entry);
                String name = chinese || material.englishName.isEmpty() ? material.anvilName : material.englishName;
                String preferred = (entry.depth() == 2 ? "· " : "") + name;
                String compact = matches == null ? groups.compactLabel(index, scrollOffset, name) : name;
                row.updateLabel(Component.literal(name), preferred, compact);
                row.setTooltip(Tooltip.create(Component.literal(material.source + " · " + material.anvilName)));
            }
        }
        for (Category key : CATEGORIES) tabs[key.ordinal()].selectedTab = key == category;
        copyButton.active = selected != null;
    }

    private void copyName() {
        if (selected == null) return;
        minecraft.keyboardHandler.setClipboard(selected.anvilName);
        copyButton.setMessage(Component.translatable("button.b23_mmp.name_copied"));
        copyFeedbackTicks = 30;
    }

    private void clearCopyFeedback() {
        copyFeedbackTicks = 0;
        copyButton.setMessage(copyLabel());
    }

    @Override public void tick() {
        super.tick();
        if (copyFeedbackTicks > 0 && --copyFeedbackTicks == 0) clearCopyFeedback();
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return rotation.start(event.button(), inPreview(event.x(), event.y())) || super.mouseClicked(event, doubleClick);
    }

    @Override public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return rotation.drag(event.button(), dx, dy) || super.mouseDragged(event, dx, dy);
    }

    @Override public boolean mouseReleased(MouseButtonEvent event) {
        return rotation.release(event.button()) || super.mouseReleased(event);
    }

    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (rotation.scroll(vertical, inPreview(x, y))) return true;
        if (layout.listArea().contains(x, y) && Double.isFinite(vertical) && vertical != 0) {
            scrollList(vertical > 0 ? -1 : 1);
            return true;
        }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }

    @Override public void removed() {
        rotation.cancelDrag();
        super.removed();
    }

    private final class CatalogRow extends Button {
        private boolean selectedTab;
        private int groupArrow;
        private CatalogLabel.Fitted visibleLabel = new CatalogLabel.Fitted("", 1);

        CatalogRow(CatalogLayout.Box box, Button.OnPress onPress) {
            super(box.x(), box.y(), box.w(), box.h(), Component.empty(), onPress, DEFAULT_NARRATION);
        }

        void updateLabel(Component accessible, String preferred, String exact) {
            setMessage(accessible);
            visibleLabel = CatalogLabel.fitComplete(preferred, exact, getWidth() - (groupArrow == 0 ? 6 : 16), font::width);
        }

        @Override protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            extractDefaultSprite(g);
            if (selectedTab) g.fill(getX() + 2, getY() + getHeight() - 3, getX() + getWidth() - 2,
                    getY() + getHeight() - 1, 0xff8ac6ab);
            int middleY = getY() + getHeight() / 2;
            if (groupArrow != 0) drawGroupArrow(g, getX() + 7, middleY, groupArrow > 0);
            drawFitted(g, visibleLabel, getX() + getWidth() / 2f + (groupArrow == 0 ? 0 : 5), middleY, TEXT);
        }
    }

    private void drawGroupArrow(GuiGraphicsExtractor g, int x, int y, boolean expanded) {
        int color = expanded ? 0xffa7ffd4 : 0xfff1fbf7;
        for (int i = 0; i < 5; i++) {
            if (expanded) g.fill(x - 4 + i, y - 2 + i, x + 5 - i, y - 1 + i, color);
            else g.fill(x - 2 + i, y - 4 + i, x - 1 + i, y + 5 - i, color);
        }
    }

    private void drawFitted(GuiGraphicsExtractor g, CatalogLabel.Fitted fitted, float cx, float cy, int color) {
        float scale = fitted.scale();
        var pose = g.pose();
        pose.pushMatrix();
        try {
            pose.translate(cx - font.width(fitted.text()) * scale / 2, cy - 9 * scale / 2);
            pose.scale(scale, scale);
            g.text(font, fitted.text(), 0, 0, color, false);
        } finally {
            pose.popMatrix();
        }
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0xa610151b);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        int left = layout.x(), top = layout.y();
        int right = left + layout.width(), bottom = top + layout.height();
        g.fill(left, top, right, bottom, 0xff202b33);
        g.fill(left, top, right, top + 2, 0xff8ac6ab);
        var preview = layout.preview();
        if (!layout.compact()) g.text(font, font.plainSubstrByWidth(title.getString(), layout.width() - 16), left + 8, top + 8, TEXT);
        if (listedRows().isEmpty()) {
            String empty = Component.translatable(matches == null || options.get(category).isEmpty()
                    ? "screen.b23_mmp.empty_slot" : "screen.b23_mmp.no_matches").getString();
            drawFitted(g, CatalogLabel.fitComplete(empty, empty, layout.sidebar() - 8, font::width),
                    left + layout.sidebar() / 2f, layout.row(0).y() + 9, MUTED);
        }
        for (int slot = 0; slot < rows.length; slot++) {
            int index = indexOfRow(slot);
            if (index >= listedRows().size()) break;
            var entry = listedRows().get(index);
            var row = layout.row(slot);
            int iconX = row.x() - 18;
            if (entry.group()) {
                if (entry.coverIndex() >= 0) {
                    var cover = options.get(category).get(entry.coverIndex());
                    g.item(sample(cover), iconX, row.y() + (row.h() - 16) / 2);
                } else {
                    g.centeredText(font, Integer.toString(entry.count()), iconX + 8, row.y() + (row.h() - 9) / 2, MUTED);
                }
            } else {
                Material material = materialAt(entry);
                if (material == selected) g.fill(iconX - 1, row.y(), row.x() - 1, row.bottom(), 0xff39584e);
                g.item(sample(material), iconX, row.y() + (row.h() - 16) / 2);
            }
        }
        int cx = preview.x() + preview.w() / 2;
        if (selected != null) {
            Component baseLabel = selected.carrierLabel();
            Component carrier = Component.translatable("screen.b23_mmp.base_item", baseLabel);
            var visibleCarrier = CatalogLabel.fitComplete(carrier.getString(), baseLabel.getString(), preview.w() - 2, font::width);
            drawFitted(g, visibleCarrier, cx, preview.y() - 15.5f, TEXT);
            if (mouseX >= preview.x() && mouseX < preview.right() && mouseY >= preview.y() - 20 && mouseY < preview.y() - 10) {
                g.setTooltipForNextFrame(font, carrier, mouseX, mouseY);
            }
        }
        g.centeredText(font, Component.translatable("screen.b23_mmp.zoom_hint"), cx, layout.zoomHint().y(), MUTED);
        if (preview.h() >= 18 && minecraft.player != null) {
            extractPreview(g, minecraft.player, preview.x(), preview.y(),
                    preview.right(), preview.bottom());
        }
        if (!layout.compact()) {
            String hint = Component.translatable("screen.b23_mmp.drag_hint").getString();
            g.centeredText(font, font.plainSubstrByWidth(hint, preview.w()), cx, bottom - 51, MUTED);
        }
        if (selected != null) {
            var name = Component.translatable("screen.b23_mmp.anvil_name", selected.anvilName);
            int nameY = layout.copy().y() - 11;
            var visibleName = CatalogLabel.fitComplete(name.getString(), selected.anvilName, preview.w() - 2, font::width);
            drawFitted(g, visibleName, cx, nameY + 4.5f, 0xffb7d9c8);
            if (mouseX >= preview.x() && mouseX < preview.right() && mouseY >= nameY && mouseY < nameY + 9) {
                g.setTooltipForNextFrame(font, name, mouseX, mouseY);
            }
        }
        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    private void extractPreview(GuiGraphicsExtractor g, LocalPlayer player,
                                int x1, int y1, int x2, int y2) {
        // Make a fresh render state, never equip the real player or mutate the extracted live stacks.
        var renderer = minecraft.getEntityRenderDispatcher().getRenderer(player);
        if (!(renderer.createRenderState(player, 1.0f) instanceof AvatarRenderState state)) return;
        if (selected != null && selected.armorMesh()) {
            if (ArtifactWearables.available(selected)) PreviewEquipment.applyWearable(state, selected.category(), sample(selected));
        } else if (selected != null) {
            var sample = sample(selected);
            var models = minecraft.getItemModelResolver();
            if (!PreviewEquipment.apply(state, selected.category(), sample,
                    (render, context) -> ReplacementModels.appendForLiving(render, sample, context, player,
                            models, minecraft.getModelManager()))) {
                // If a dynamic model changes between the probe and application, discard the touched GUI state.
                if (!(renderer.createRenderState(player, 1.0f) instanceof AvatarRenderState baseline)) return;
                state = baseline;
            }
        }
        state.shadowPieces.clear();
        state.outlineColor = 0;
        state.nameTag = null;
        state.displayFireAnimation = false;
        state.passengerOffset = Vec3.ZERO;
        state.pose = Pose.STANDING;
        state.isInvisible = false;
        state.isInvisibleToPlayer = false;
        state.isSpectator = false;
        state.hasRedOverlay = false;
        state.deathTime = 0;
        state.isCrouching = false;
        state.isPassenger = false;
        state.isVisuallySwimming = false;
        state.isFallFlying = false;
        state.isAutoSpinAttack = false;
        state.fallFlyingTimeInTicks = 0;
        state.swimAmount = 0;
        state.walkAnimationSpeed = 0;
        state.swingAnimation = 0;
        state.arrowCount = 0;
        state.stingerCount = 0;
        state.parrotOnLeftShoulder = null;
        state.parrotOnRightShoulder = null;
        float oldScale = Math.max(0.01f, state.scale);
        state.boundingBoxWidth /= oldScale;
        state.boundingBoxHeight = 1.8f;
        state.scale = 1;
        state.bodyRot = 180 + rotation.yaw();
        state.yRot = 0;
        state.xRot = 0;
        var tilt = new Quaternionf().rotateX((float)Math.toRadians(rotation.pitch()));
        var orientation = new Quaternionf().rotateZ((float)Math.PI).mul(tilt);
        float scale = Math.min((y2 - y1) / 2.65f, (x2 - x1) / 1.9f);
        g.entity(state, scale * rotation.zoom(), PreviewRotation.centeredTranslation(orientation),
                orientation, tilt, x1, y1, x2, y2);
    }

    @Override public boolean isPauseScreen() { return false; }
}
