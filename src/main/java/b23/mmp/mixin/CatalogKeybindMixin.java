package b23.mmp.mixin;

import b23.mmp.client.CatalogKey;
import b23.mmp.client.MaterialCatalogScreen;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class CatalogKeybindMixin {
    @Inject(method = "handleKeybinds()V", at = @At("TAIL"))
    private void b23mmp$openCatalog(CallbackInfo ci) {
        if (!CatalogKey.OPEN.consumeClick()) return;
        while (CatalogKey.OPEN.consumeClick()) { /* Coalesce queued presses into one screen. */ }
        Minecraft game = (Minecraft)(Object)this;
        if (game.player != null && game.level != null && game.gui.screen() == null && game.gui.overlay() == null) {
            game.gui.setScreen(new MaterialCatalogScreen());
        }
    }
}
