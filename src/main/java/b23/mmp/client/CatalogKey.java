package b23.mmp.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

public final class CatalogKey {
    public static final KeyMapping OPEN = new KeyMapping("key.b23_mmp.open_catalog",
            InputConstants.Type.KEYBOARD, InputConstants.KEY_F7, KeyMapping.Category.MISC);

    private CatalogKey() { }
}
