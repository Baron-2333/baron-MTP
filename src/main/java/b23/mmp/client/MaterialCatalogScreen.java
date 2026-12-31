package b23.mmp.client;

import b23.mmp.Appearance.Material;
import b23.mmp.Appearance.Category;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.Arrays;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemDisplayContext;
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
    private Button previousPage;
    private Button nextPage;
    private int page;
    private final ItemStack[] samples = new ItemStack[MATERIALS.length];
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
            categoryGroups.put(key, new CatalogGroups(list.stream().map(material -> material.source).toList(),
                    list.stream().map(material -> material.anvilName).toList()));
        }
        outfit = new PreviewOutfit<>(options);
        outfit.select(Category.HEAD, MATERIALS[0]);
        groups = categoryGroups.get(category);
        selected = outfit.get(category);
    }

    @Override protected void init() {
        chinese = minecraft.getLanguageManager().getSelected().startsWith("zh");
        layout = CatalogLayout.create(width, height);
        page = Math.clamp(page, 0, pageCount() - 1);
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
        previousPage = addFooter(layout.previousPage(), Component.literal("‹"), ignored -> movePage(-1));
        nextPage = addFooter(layout.nextPage(), Component.literal("›"), ignored -> movePage(1));
        previousPage.setTooltip(Tooltip.create(Component.translatable("button.b23_mmp.previous_page")));
        nextPage.setTooltip(Tooltip.create(Component.translatable("button.b23_mmp.next_page")));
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
        selected = outfit.get(key);
        page = 0;
        clearCopyFeedback();
        updateRows();
    }

    private void randomizeOutfit() {
        outfit.randomize(ThreadLocalRandom.current());
        if (options.get(category).isEmpty()) switchCategory(Category.HEAD);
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

    private int pageCount() { return layout.pageCount(groups.visibleRows().size()); }

    private int indexOfRow(int slot) { return layout.startIndex(page, groups.visibleRows().size()) + slot; }

    private ItemStack sample(Material material) {
        int index = material.ordinal();
        if (samples[index] == null) samples[index] = material.previewStack();
        return samples[index];
    }

    private void selectVisible(int slot) {
        int index = indexOfRow(slot);
        if (index >= groups.visibleRows().size()) return;
        var entry = groups.visibleRows().get(index);
        if (entry.group()) {
            groups.toggle(index);
            page = Math.clamp(page, 0, pageCount() - 1);
        } else {
            selected = materialAt(entry);
            outfit.select(category, selected);
            clearCopyFeedback();
        }
        updateRows();
    }

    private void movePage(int direction) {
        int target = Math.clamp(page + direction, 0, pageCount() - 1);
        if (target == page) return;
        page = target;
        updateRows();
    }

    private void updateRows() {
        for (int slot = 0; slot < rows.length; slot++) {
            int index = indexOfRow(slot);
            CatalogRow row = rows[slot];
            row.visible = row.active = index < groups.visibleRows().size();
            if (!row.visible) continue;
            var entry = groups.visibleRows().get(index);
            if (entry.group()) {
                String text = entry.label() + " (" + entry.count() + ")";
                String prefixed = (entry.expanded() ? "▾ " : "▸ ") + text;
                row.updateLabel(Component.literal(prefixed), prefixed, (entry.expanded() ? "▾ " : "▸ ") + entry.label());
                row.setTooltip(Tooltip.create(Component.literal(text)));
            } else {
                Material material = materialAt(entry);
                String name = chinese ? material.anvilName : material.englishName;
                String preferred = (entry.depth() == 2 ? "· " : "") + name;
                String compact = groups.compactLabel(index, indexOfRow(0), name);
                row.updateLabel(Component.literal(name), preferred, compact);
                row.setTooltip(Tooltip.create(Component.literal(material.source + " · " + material.anvilName)));
            }
        }
        for (Category key : CATEGORIES) tabs[key.ordinal()].selectedTab = key == category;
        copyButton.active = selected != null;
        previousPage.active = page > 0;
        nextPage.active = page + 1 < pageCount();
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
            movePage(vertical > 0 ? -1 : 1);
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
        private CatalogLabel.Fitted visibleLabel = new CatalogLabel.Fitted("", 1);

        CatalogRow(CatalogLayout.Box box, Button.OnPress onPress) {
            super(box.x(), box.y(), box.w(), box.h(), Component.empty(), onPress, DEFAULT_NARRATION);
        }

        void updateLabel(Component accessible, String preferred, String exact) {
            setMessage(accessible);
            visibleLabel = CatalogLabel.fitComplete(preferred, exact, getWidth() - 6, font::width);
        }

        @Override protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            extractDefaultSprite(g);
            if (selectedTab) g.fill(getX() + 2, getY() + getHeight() - 3, getX() + getWidth() - 2,
                    getY() + getHeight() - 1, 0xff8ac6ab);
            drawFitted(g, visibleLabel, getX() + getWidth() / 2f, getY() + getHeight() / 2f, TEXT);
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
        if (groups.visibleRows().isEmpty()) {
            String empty = Component.translatable("screen.b23_mmp.empty_slot").getString();
            drawFitted(g, CatalogLabel.fitComplete(empty, empty, layout.sidebar() - 8, font::width),
                    left + layout.sidebar() / 2f, layout.row(0).y() + 9, MUTED);
        }
        for (int slot = 0; slot < rows.length; slot++) {
            int index = indexOfRow(slot);
            if (index >= groups.visibleRows().size()) break;
            var entry = groups.visibleRows().get(index);
            var row = layout.row(slot);
            int iconX = row.x() - 18;
            if (entry.group()) {
                g.centeredText(font, Integer.toString(entry.count()), iconX + 8, row.y() + (row.h() - 9) / 2, MUTED);
            } else {
                Material material = materialAt(entry);
                if (material == selected) g.fill(iconX - 1, row.y(), row.x() - 1, row.bottom(), 0xff39584e);
                g.item(sample(material), iconX, row.y() + (row.h() - 16) / 2);
            }
        }
        drawPageCounter(g);
        int cx = preview.x() + preview.w() / 2;
        if (selected != null) {
            Component baseLabel = selected.baseItemLabel();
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

    private void drawPageCounter(GuiGraphicsExtractor g) {
        var box = layout.pageCounter();
        String label = (page + 1) + "/" + pageCount();
        int labelWidth = font.width(label);
        float scale = CatalogLayout.pageCounterScale(labelWidth, box.w());
        var pose = g.pose();
        pose.pushMatrix();
        try {
            pose.translate(box.x() + (box.w() - labelWidth * scale) / 2, box.y() + (box.h() - 9 * scale) / 2);
            pose.scale(scale, scale);
            g.text(font, label, 0, 0, MUTED, false);
        } finally {
            pose.popMatrix();
        }
    }

    private void extractPreview(GuiGraphicsExtractor g, LocalPlayer player,
                                int x1, int y1, int x2, int y2) {
        // Make a fresh render state, never equip the real player or mutate the extracted live stacks.
        var renderer = minecraft.getEntityRenderDispatcher().getRenderer(player);
        if (!(renderer.createRenderState(player, 1.0f) instanceof AvatarRenderState state)) return;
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
        state.isUsingItem = false;
        state.swingAnimation = 0;
        state.showCape = false;
        state.arrowCount = 0;
        state.stingerCount = 0;
        state.parrotOnLeftShoulder = null;
        state.parrotOnRightShoulder = null;
        float oldScale = Math.max(0.01f, state.scale);
        state.boundingBoxWidth /= oldScale;
        state.boundingBoxHeight = 1.8f;
        state.scale = 1;
        state.headEquipment = ItemStack.EMPTY;
        state.chestEquipment = ItemStack.EMPTY;
        state.legsEquipment = ItemStack.EMPTY;
        state.feetEquipment = ItemStack.EMPTY;
        state.wornHeadType = null;
        state.wornHeadProfile = null;
        state.headItem.clear();
        state.heldOnHead.clear();
        state.leftHandItemState.clear();
        state.rightHandItemState.clear();
        state.leftHandItemStack = ItemStack.EMPTY;
        state.rightHandItemStack = ItemStack.EMPTY;
        state.leftArmPose = ArmPose.EMPTY;
        state.rightArmPose = ArmPose.EMPTY;
        var models = minecraft.getItemModelResolver();
        Material hat = outfit.get(Category.HEAD);
        if (hat != null) models.updateForLiving(state.headItem, sample(hat), ItemDisplayContext.HEAD, player);
        Material held = outfit.get(Category.HAND);
        if (held != null) {
            ItemStack sample = sample(held);
            boolean leftHand = state.mainArm == HumanoidArm.LEFT;
            ItemStackRenderState hand = leftHand ? state.leftHandItemState : state.rightHandItemState;
            models.updateForLiving(hand, sample, leftHand ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                    : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, player);
            if (leftHand) {
                state.leftHandItemStack = sample;
                state.leftArmPose = ArmPose.ITEM;
            } else {
                state.rightHandItemStack = sample;
                state.rightArmPose = ArmPose.ITEM;
            }
        }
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
