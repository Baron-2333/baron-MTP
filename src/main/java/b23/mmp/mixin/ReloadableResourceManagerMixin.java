package b23.mmp.mixin;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ReloadableResourceManager.class)
abstract class ReloadableResourceManagerMixin {
    @Shadow @Final private PackType type;

    @ModifyVariable(method = "createReload", at = @At("HEAD"), argsOnly = true)
    private List<PackResources> b23mmp$addBundledPack(List<PackResources> packs) {
        if (type != PackType.CLIENT_RESOURCES || packs.stream().anyMatch(p -> "b23_mmp".equals(p.packId()))) {
            return packs;
        }
        var root = FabricLoader.getInstance().getModContainer("b23_mmp").orElseThrow()
                .getRootPaths().getFirst();
        var updated = new ArrayList<>(packs);
        var location = new PackLocationInfo("b23_mmp", Component.literal("B23-MTP"), PackSource.BUILT_IN, Optional.empty());
        // Lower priority than selected packs; only our own namespace is bundled.
        updated.add(0, new PathPackResources(location, root));
        return updated;
    }
}
