package b23.mmp.client;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import com.mojang.blaze3d.platform.InputConstants;

class PreviewRotationTest {
    public static void main(String[] args) throws Exception {
        Class<?> type;
        try { type = Class.forName("b23.mmp.client.PreviewRotation"); }
        catch (ClassNotFoundException e) { throw new AssertionError("Manual drag rotation is not implemented", e); }
        Constructor<?> ctor = type.getConstructor();
        Object rotation = ctor.newInstance();
        Method start = type.getMethod("start", int.class, boolean.class);
        Method drag = type.getMethod("drag", int.class, double.class, double.class);
        Method release = type.getMethod("release", int.class);
        Method reset = type.getMethod("reset");
        Method yaw = type.getMethod("yaw");
        Method pitch = type.getMethod("pitch");
        int left = InputConstants.MOUSE_BUTTON_LEFT;
        int right = InputConstants.MOUSE_BUTTON_RIGHT;
        check(!(Boolean)start.invoke(rotation, left, false), "cannot start outside preview");
        check(!(Boolean)start.invoke(rotation, 9, true), "other buttons are not captured");
        check(!(Boolean)drag.invoke(rotation, left, 30., 20.), "hover does not rotate");
        check((Boolean)start.invoke(rotation, left, true), "left press starts yaw");
        check((Boolean)drag.invoke(rotation, left, 60., 70.), "left drag is handled");
        check((Float)yaw.invoke(rotation) < 0 && (Float)pitch.invoke(rotation) == 0, "drag right must turn the preview in the corrected yaw direction only");
        check(!(Boolean)drag.invoke(rotation, right, 30., 40.), "wrong button must not move captured axis");
        check((Boolean)release.invoke(rotation, left), "left release ends drag");
        check(!(Boolean)drag.invoke(rotation, left, 60., 60.), "release stops rotation");
        float keptYaw = (Float)yaw.invoke(rotation);
        check((Boolean)start.invoke(rotation, right, true), "right press starts pitch");
        check((Boolean)drag.invoke(rotation, right, 90., 10000.), "right drag is handled");
        check((Float)yaw.invoke(rotation) == keptYaw && (Float)pitch.invoke(rotation) == 85, "pitch clamps without changing yaw");
        check((Boolean)drag.invoke(rotation, right, 0., -20000.), "pitch can rotate back");
        check((Float)pitch.invoke(rotation) == -85, "negative pitch also clamps");
        Method offset = type.getMethod("centeredTranslation", Quaternionf.class);
        for (float angle : new float[]{-85, -45, 0, 45, 85}) {
            Quaternionf orientation = new Quaternionf().rotateZ((float)Math.PI).rotateX((float)Math.toRadians(angle));
            Vector3f torso = orientation.transform(new Vector3f(0, 1.126f, 0));
            torso.add((Vector3f)offset.invoke(null, orientation));
            check(torso.distance(0, -0.086f, 0) < 0.0001f, "torso anchor must remain fixed at pitch " + angle);
        }
        reset.invoke(rotation);
        check((Float)yaw.invoke(rotation) == 0 && (Float)pitch.invoke(rotation) == 0, "reset returns front view");
        check(!(Boolean)drag.invoke(rotation, right, 30., 30.), "reset releases the capture");
        System.out.println("PreviewRotationTest: axis isolation, bounds, release and reset passed");
    }

    private static void check(boolean ok, String reason) {
        if (!ok) throw new AssertionError(reason);
    }
}
