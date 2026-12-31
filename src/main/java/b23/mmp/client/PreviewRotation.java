package b23.mmp.client;

import com.mojang.blaze3d.platform.InputConstants;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class PreviewRotation {
    private static final double DEGREES_PER_PIXEL = 1.2;
    private int button;
    private float yaw;
    private float pitch;

    public boolean start(int pressed, boolean inside) {
        if (!inside || button != 0 || (pressed != InputConstants.MOUSE_BUTTON_LEFT
                && pressed != InputConstants.MOUSE_BUTTON_RIGHT)) return false;
        button = pressed;
        return true;
    }

    public boolean drag(int pressed, double dx, double dy) {
        if (button == 0 || button != pressed) return false;
        if (button == InputConstants.MOUSE_BUTTON_LEFT) {
            if (Double.isFinite(dx)) yaw = (float)((yaw - dx * DEGREES_PER_PIXEL) % 360);
        } else if (Double.isFinite(dy)) {
            pitch = (float)Math.clamp(pitch + dy * DEGREES_PER_PIXEL, -85, 85);
        }
        return true;
    }

    public boolean release(int released) {
        if (button == 0 || button != released) return false;
        cancelDrag();
        return true;
    }

    public void cancelDrag() { button = 0; }

    public void reset() {
        yaw = 0;
        pitch = 0;
        cancelDrag();
    }

    public static Vector3f centeredTranslation(Quaternionf orientation) {
        // Vanilla's standing body starts at 1.501 units; the torso center is 6 model pixels lower.
        // The GUI applies translation before rotation. Subtract the rotated torso point to hold it fixed.
        return orientation.transform(new Vector3f(0, -1.126f, 0)).add(0, -0.086f, 0);
    }

    public float yaw() { return yaw; }
    public float pitch() { return pitch; }
}
