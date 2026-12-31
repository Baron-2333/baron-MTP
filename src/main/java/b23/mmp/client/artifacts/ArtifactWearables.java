package b23.mmp.client.artifacts;

import b23.mmp.Appearance;
import b23.mmp.Appearance.Material;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public final class ArtifactWearables {
    private record Geometry(Supplier<MeshDefinition> mesh, int width, int height) {
        ModelPart bake() { return LayerDefinition.create(mesh.get(), width, height).bakeRoot(); }
    }

    private static final Geometry DRINKING_HAT = new Geometry(HeadMeshDefinitions::createDrinkingHat, 64, 32);
    private static final Map<String, Geometry> GEOMETRY = Map.of(
            "bunny_hoppers", new Geometry(LegsMeshDefinitions::createBunnyHoppers, 64, 32),
            "snorkel", new Geometry(HeadMeshDefinitions::createSnorkel, 64, 32),
            "night_vision_goggles", new Geometry(HeadMeshDefinitions::createNightVisionGoggles, 32, 32),
            "plastic_drinking_hat", DRINKING_HAT,
            "novelty_drinking_hat", DRINKING_HAT,
            "villager_hat", new Geometry(() -> HeadMeshDefinitions.createBrimmedHat(CubeListBuilder.create()), 32, 32),
            "superstitious_hat", new Geometry(HeadMeshDefinitions::createSuperstitiousHat, 64, 32),
            "anglers_hat", new Geometry(HeadMeshDefinitions::createAnglersHat, 32, 32),
            "cowboy_hat", new Geometry(HeadMeshDefinitions::createCowboyHat, 32, 32));

    private ArtifactWearables() { }

    public static Material match(ItemStack stack, EquipmentSlot slot) {
        Material material = Appearance.materialFor(stack);
        if (material == null || !material.armorMesh()) return null;
        return switch (material.category()) {
            case HEAD -> slot == EquipmentSlot.HEAD ? material : null;
            case FEET -> slot == EquipmentSlot.FEET ? material : null;
            default -> null;
        };
    }

    private static String key(Material material) { return material.model.getPath().substring("artifacts/".length()); }

    public static ModelPart bake(Material material) { return GEOMETRY.get(key(material)).bake(); }

    private static Identifier texture(Material material, boolean glow) {
        String key = key(material);
        if (key.equals("night_vision_goggles")) key = "night_vision_goggles/" + key;
        return Identifier.fromNamespaceAndPath("b23_mmp", "textures/entity/artifacts/" + key + (glow ? "_overlay" : "") + ".png");
    }

    public static boolean available(Material material) {
        return material.armorMesh() && GEOMETRY.containsKey(key(material))
                && Minecraft.getInstance().getResourceManager().getResource(texture(material, false)).isPresent();
    }

    public static <S extends HumanoidRenderState> boolean submit(Material material, HumanoidModel<? super S> parent,
            S state, PoseStack pose, SubmitNodeCollector collector, int light) {
        if (!available(material)) return false;
        boolean translucent = key(material).equals("snorkel");
        // Each deferred submission owns its pose data, including the optional full-bright layer.
        var model = new WornModel<>(bake(material), parent, translucent);
        var base = texture(material, false);
        collector.order(0).submitModel(model, state, pose, model.renderType(base), light,
                OverlayTexture.NO_OVERLAY, state.outlineColor);
        if (key(material).equals("night_vision_goggles")) {
            var glow = texture(material, true);
            if (Minecraft.getInstance().getResourceManager().getResource(glow).isPresent()) {
                collector.order(1).submitModel(model, state, pose, model.renderType(glow),
                        LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, state.outlineColor);
            }
        }
        return true;
    }

    private static final class WornModel<S extends HumanoidRenderState> extends Model<S> {
        private final HumanoidModel<? super S> parent;

        WornModel(ModelPart mesh, HumanoidModel<? super S> parent, boolean translucent) {
            super(mesh, translucent ? RenderTypes::entityTranslucent : RenderTypes::armorCutoutNoCull);
            this.parent = parent;
        }

        @Override public void setupAnim(S state) {
            super.setupAnim(state);
            parent.setupAnim(state);
            root().loadPose(parent.root().storePose());
            follow("head", parent.head);
            follow("left_leg", parent.leftLeg);
            follow("right_leg", parent.rightLeg);
        }

        private void follow(String part, ModelPart parentPart) {
            if (root().hasChild(part)) root().getChild(part).loadPose(parentPart.storePose());
        }
    }
}
