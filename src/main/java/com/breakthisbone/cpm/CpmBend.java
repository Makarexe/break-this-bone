package com.breakthisbone.cpm;

import com.tom.cpl.math.MatrixStack;
import com.zigythebird.bendable_cuboids.api.BendableCube;
import com.zigythebird.bendable_cuboids.api.BendableModelPart;
import com.zigythebird.bendable_cuboids.impl.BendUtil;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.function.Function;

/**
 * Состояние «сейчас CPM рисует эту часть тела». Пока оно задано, вершины кубов CPM пропускаются
 * через ту же функцию изгиба, которую Bendable Cuboids применяет к ванильному кубу этой части.
 * Всё происходит в системе координат части тела (до её поворота), как у ванильной модели.
 */
public final class CpmBend {
    private static float FORCE = Float.parseFloat(System.getProperty("btb.forcebend", "0"));
    private static int calls;
    private static final java.util.Map<Object, Boolean> ACTIVE = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static Function<Vector3f, Vector3f> bend;
    private static final Matrix4f PART = new Matrix4f();
    private static final Matrix4f PART_INV = new Matrix4f();
    private static final Vector3f TMP = new Vector3f();
    private static final Vector3f TMP2 = new Vector3f();

    private CpmBend() {
    }

    /** vanilla — ванильная часть тела, из которой PlayerAnimationLibrary уже взял изгиб. */
    public static void begin(Object vanilla, MatrixStack stack, Object model, String boneName) {
        boolean body = "torso".equals(boneName);
        if (System.getProperty("btb.debug") != null && calls++ % 60 == 0) {
            try {
                FORCE = Float.parseFloat(java.nio.file.Files.readString(java.nio.file.Path.of("btb-force.txt")).trim());
            } catch (Exception ignored) {
            }
        }
        bend = null;
        if (FORCE == -99F) {
            return; // только для отладки: изгиб выключен (btb-force.txt = -99)
        }
        if (!(vanilla instanceof BendableModelPart part)) {
            return;
        }
        BendableCube cube = part.bc$getCuboid(0);
        Float animBend = Boolean.TRUE.equals(ACTIVE.get(model)) ? palBend(model, boneName) : Float.valueOf(0F);
        if (cube != null && animBend != null) {
            cube.applyBend(animBend);
        }
        if (cube != null && FORCE != 0 && !body) {
            cube.applyBend(FORCE); // только для отладки: -Dbtb.forcebend=1.2
        }
        if (cube == null || Math.abs(cube.getBend()) < 1.0E-4F) {
            return;
        }
        bend = BendUtil.getBend(cube);
        PART.setTransposed(stack.getLast().getMatrixArray());
        PART.invert(PART_INV);
    }

    public static void end() {
        bend = null;
    }

    public static boolean active() {
        return bend != null;
    }

    /** Точка в системе корня модели → та же точка после изгиба. out = {x, y, z}. */
    public static void apply(float[] p) {
        TMP.set(p[0], p[1], p[2]);
        PART_INV.transformPosition(TMP);
        TMP.mul(16.0F); // функция изгиба работает в пикселях модели
        Vector3f bent = bend.apply(TMP);
        bent.mul(1.0F / 16.0F);
        PART.transformPosition(bent);
        p[0] = bent.x;
        p[1] = bent.y;
        p[2] = bent.z;
    }

    /** Нормаль: направление, в которое смещается точка, сдвинутая вдоль неё на малый шаг. */
    public static void applyNormal(float[] pos, float[] n) {
        float e = 0.01F;
        float[] a = {pos[0], pos[1], pos[2]};
        float[] b = {pos[0] + n[0] * e, pos[1] + n[1] * e, pos[2] + n[2] * e};
        apply(a);
        apply(b);
        TMP2.set(b[0] - a[0], b[1] - a[1], b[2] - a[2]);
        if (TMP2.lengthSquared() > 1.0E-12F) {
            TMP2.normalize();
            n[0] = TMP2.x;
            n[1] = TMP2.y;
            n[2] = TMP2.z;
        }
    }

    /** Изгиб, который PlayerAnimationLibrary записал в свою «кость» модели игрока (поле pal$имя). null — не нашли. */
    private static Float palBend(Object model, String boneName) {
        if (model == null || boneName == null) {
            return null;
        }
        try {
            java.lang.reflect.Field f = null;
            for (Class<?> c = model.getClass(); c != null && f == null; c = c.getSuperclass()) {
                try {
                    f = c.getDeclaredField("pal$" + boneName);
                } catch (NoSuchFieldException ignored) {
                }
            }
            if (f == null) {
                return null;
            }
            f.setAccessible(true);
            Object bone = f.get(model);
            return bone == null ? null : bone.getClass().getField("bend").getFloat(bone);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    public static String boneName(Object part) {
        if (part == com.tom.cpm.shared.model.PlayerModelParts.HEAD) return "head";
        if (part == com.tom.cpm.shared.model.PlayerModelParts.BODY) return "torso";
        if (part == com.tom.cpm.shared.model.PlayerModelParts.LEFT_ARM) return "leftArm";
        if (part == com.tom.cpm.shared.model.PlayerModelParts.RIGHT_ARM) return "rightArm";
        if (part == com.tom.cpm.shared.model.PlayerModelParts.LEFT_LEG) return "leftLeg";
        if (part == com.tom.cpm.shared.model.PlayerModelParts.RIGHT_LEG) return "rightLeg";
        return null;
    }

    /** Вызывается из setupAnim модели игрока: идёт ли сейчас анимация PlayerAnimationLibrary. */
    public static void setActive(Object model, Object state) {
        boolean active = false;
        try {
            Object manager = state.getClass().getMethod("playerAnimLib$getAnimManager").invoke(state);
            active = manager != null && (Boolean) manager.getClass().getMethod("isActive").invoke(manager);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
        }
        ACTIVE.put(model, active);
    }
}
