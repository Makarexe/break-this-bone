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
    private static Function<Vector3f, Vector3f> bend;
    private static final Matrix4f PART = new Matrix4f();
    private static final Matrix4f PART_INV = new Matrix4f();
    private static final Vector3f TMP = new Vector3f();
    private static final Vector3f TMP2 = new Vector3f();

    private CpmBend() {
    }

    /** vanilla — ванильная часть тела, из которой PlayerAnimationLibrary уже взял изгиб. */
    public static void begin(Object vanilla, MatrixStack stack) {
        bend = null;
        if (!(vanilla instanceof BendableModelPart part)) {
            return;
        }
        BendableCube cube = part.bc$getCuboid(0);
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
        Vector3f bent = bend.apply(TMP);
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
}
