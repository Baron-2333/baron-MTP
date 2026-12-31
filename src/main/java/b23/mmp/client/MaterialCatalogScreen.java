package b23.mmp.client;

import b23.mmp.Appearance.Material;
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
    private Material selected = MATERIALS[0];
    private final Button[] rows = new Button[MATERIALS.length];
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
    }

    @Override protected void init() {
        chinese = minecraft.getLanguageManager().getSelected().startsWith("zh");
        layout = CatalogLayout.create(width, height);
        for (Material material : MATERIALS) {
            int i = material.ordinal();
            if (samples[i] == null) samples[i] = material.previewStack();
            var box = layout.row(i);
            Button row = Button.builder(label(material), ignored -> select(material))
                    .bounds(box.x(), box.y(), box.w(), box.h()).build();
            row.setTooltip(Tooltip.create(Component.literal(material.source + " · " + material.anvilName)));
            rows[i] = addRenderableWidget(row);
        }
        copyButton = addFooter(layout.copy(), copyLabel(), ignored -> copyName());
        copyButton.setTooltip(Tooltip.create(Component.translatable("button.b23_mmp.copy_name")));
        addFooter(layout.reset(), Component.translatable(layout.compact() ? "button.b23_mmp.reset_short" : "button.b23_mmp.reset_view"),
                ignored -> rotation.reset());
        addFooter(layout.done(), Component.translatable("gui.done"), ignored -> onClose());
        rotation.cancelDrag();
        select(selected);
    }

    private Button addFooter(CatalogLayout.Box box, Component label, Button.OnPress onPress) {
        return addRenderableWidget(Button.builder(label, onPress).bounds(box.x(), box.y(), box.w(), box.h()).build());
    }

    private Component copyLabel() {
        return Component.translatable(layout.compact() ? "button.b23_mmp.copy_short" : "button.b23_mmp.copy_name");
    }

    private void select(Material material) {
        selected = material;
        clearCopyFeedback();
        for (Material option : MATERIALS) rows[option.ordinal()].setMessage(label(option));
    }

    private void copyName() {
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
        return rotation.scroll(vertical, inPreview(x, y)) || super.mouseScrolled(x, y, horizontal, vertical);
    }

    @Override public void removed() {
        rotation.cancelDrag();
        super.removed();
    }

    private Component label(Material material) {
        String name = (material == selected ? "▸ " : "") + (chinese ? material.anvilName : material.englishName);
        return Component.literal(font.plainSubstrByWidth(name, Math.max(1, layout.row(material.ordinal()).w() - 6)));
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0xa610151b);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        int left = layout.x(), top = layout.y();
        int right = left + layout.width(), bottom = top + layout.height();
        int split = left + layout.sidebar();
        g.fill(left, top, right, bottom, 0xff202b33);
        g.fill(left, top, right, top + 2, 0xff8ac6ab);
        var preview = layout.preview();
        g.fill(split, preview.y() - 21, right - 6, layout.copy().y() - 4, 0xff151e25);
        g.text(font, font.plainSubstrByWidth(title.getString(), layout.width() - 16), left + 8, top + 8, TEXT);
        for (Material material : MATERIALS) {
            var row = layout.row(material.ordinal());
            int iconX = row.x() - 18;
            if (material == selected) g.fill(iconX - 1, row.y(), row.x() - 1, row.bottom(), 0xff39584e);
            g.item(samples[material.ordinal()], iconX, row.y() + (row.h() - 16) / 2);
        }
        int cx = preview.x() + preview.w() / 2;
        g.centeredText(font, titleText(selected), cx, preview.y() - 20, TEXT);
        g.centeredText(font, Component.translatable("screen.b23_mmp.zoom_hint"), cx, layout.zoomHint().y(), MUTED);
        if (preview.h() >= 18 && minecraft.player != null) {
            extractPreview(g, minecraft.player, samples[selected.ordinal()], preview.x(), preview.y(),
                    preview.right(), preview.bottom());
        }
        if (!layout.compact()) {
            String hint = Component.translatable("screen.b23_mmp.drag_hint").getString();
            g.centeredText(font, font.plainSubstrByWidth(hint, preview.w()), cx, bottom - 51, MUTED);
        }
        String name = (layout.compact() ? "" : chinese ? "铁砧命名：" : "Anvil: ") + selected.anvilName;
        g.centeredText(font, font.plainSubstrByWidth(name, preview.w()), cx, layout.copy().y() - 11, 0xffb7d9c8);
        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    private String titleText(Material material) {
        return font.plainSubstrByWidth(chinese ? material.anvilName : material.englishName,
                layout.preview().w());
    }

    private void extractPreview(GuiGraphicsExtractor g, LocalPlayer player, ItemStack sample,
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
        if (selected == Material.WITCH_HAT) {
            models.updateForLiving(state.headItem, sample, ItemDisplayContext.HEAD, player);
        } else {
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
