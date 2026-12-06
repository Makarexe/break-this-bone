package com.breakthisbone.cpm;

import com.tom.cpl.math.MatrixStack;
import com.zigythebird.bendable_cuboids.api.BendableCube;
import com.zigythebird.bendable_cuboids.api.BendableModelPart;
import com.zigythebird.bendable_cuboids.impl.BendUtil;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Сгиб частей тела моделей CPM по изгибу, который PlayerAnimationLibrary записал для ванильной части.
 * <p>
 * Функция Bendable Cuboids рассчитана на её собственный куб (с вершинами на линии сгиба и известной толщиной),
 * поэтому на произвольных кубах CPM даёт клинья и шипы. Здесь сгиб свой: всё по одну сторону от плоскости сустава
 * поворачивается целиком (тем же поворотом, что у Bendable Cuboids), в узкой полосе у сустава угол растёт
 * плавно, а грани, пересекающие полосу, режутся по её границам на куски (см. {@link #emitQuad}).
 */
public final class CpmBend {
    /** Метка «поля нет» для кэша рефлексии (ConcurrentHashMap не хранит null). */
    private static final Object NO_FIELD = null;
    /** Только для отладки (BtbDebug): принудительный изгиб; -99 — изгиб выключен. */
    public static volatile float debugForce = Float.parseFloat(System.getProperty("btb.forcebend", "0"));
    private static final java.util.Map<Class<?>, java.util.Map<String, java.lang.reflect.Field>> BONES = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<Class<?>, java.lang.reflect.Method[]> ANIM = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<Object, Float> SIDE = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static final java.util.Map<Class<?>, java.lang.reflect.Field> BEND = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.lang.reflect.Field NONE;

    static {
        try {
            NONE = CpmBend.class.getDeclaredField("NO_FIELD");
        } catch (NoSuchFieldException e) {
            throw new IllegalStateException(e);
        }
    }
    private static final java.util.Map<Object, Boolean> ACTIVE = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    private static boolean active;
    /** Какая сторона поворачивается: +1 — где local y больше, чем у сустава (руки, ноги), −1 — где меньше (торс). */
    private static float side;
    private static float pivotY;
    private static float pivotZ;
    private static float angle;
    /**
     * Полуширина полосы сустава, пиксели: в ней угол плавно растёт от 0 до полного. Без полосы точка на волосок выше
     * и ниже сустава поворачивалась бы на разный угол, и вершины у самой линии сустава дрожали бы от погрешностей.
     */
    private static final float BAND = 1.0F;
    private static final float[] CUTS = {-BAND, 0F, BAND};
    private static final Matrix4f PART = new Matrix4f();
    private static final Matrix4f PART_INV = new Matrix4f();

    private CpmBend() {
    }

    /** vanilla — ванильная часть тела, из которой PlayerAnimationLibrary уже взял изгиб. */
    public static void begin(Object vanilla, MatrixStack stack, Object model, String boneName) {
        active = false;
        float force = debugForce;
        if (force == -99F || !(vanilla instanceof BendableModelPart part)) {
            return; // -99 только для отладки: изгиб выключен
        }
        BendableCube cube = part.bc$getCuboid(0);
        if (cube == null) {
            return;
        }
        Float animBend = Boolean.TRUE.equals(ACTIVE.get(model)) ? palBend(model, boneName) : Float.valueOf(0F);
        cube.applyBend(animBend == null ? 0F : animBend);
        if (force != 0 && force > -90F && !"torso".equals(boneName)) {
            cube.applyBend(force); // только для отладки: -Dbtb.forcebend=1.2
        }
        angle = cube.getBend();
        if (Math.abs(angle) < 1.0E-4F) {
            return;
        }
        angle = Math.max(-(float) Math.PI, Math.min((float) Math.PI, angle));
        float px = cube.getBendX();
        pivotY = cube.getBendY();
        pivotZ = cube.getBendZ();
        // Какая половина подвижна — спрашиваем у самой Bendable Cuboids: точку на подвижной стороне её функция сдвигает.
        side = SIDE.computeIfAbsent(cube, c -> {
            Vector3f probe = new Vector3f(px, pivotY + 5F, pivotZ);
            return BendUtil.getBend((BendableCube) c, 1F).apply(new Vector3f(probe)).distanceSquared(probe) > 1.0E-4F ? 1F : -1F;
        });
        PART.setTransposed(stack.getLast().getMatrixArray());
        PART.invert(PART_INV);
        active = true;
    }

    public static void end() {
        active = false;
    }

    public static boolean active() {
        return active;
    }

    /** Расстояние (система части, пиксели) от плоскости сустава в сторону подвижной половины. */
    private static float sideOf(float localY) {
        return (localY - pivotY) * side;
    }

    /** Угол поворота точки: 0 до полосы сустава, полный после неё, внутри — линейно. */
    private static float angleAt(float d) {
        return angle * Math.max(0F, Math.min(1F, (d + BAND) / (2F * BAND)));
    }

    /**
     * Одна грань CPM: 4 вершины по 12 чисел (x y z, r g b a, u v, nx ny nz), координаты в системе корня модели (блоки).
     * Грань режется плоскостями полосы сустава на куски, каждый кусок поворачивается на свой угол.
     * Пишет в out четырёхугольники (по 48 чисел — 4 вершины подряд) и возвращает их число.
     */
    public static int emitQuad(float[][] quad, float[][] out) {
        List<float[]> poly = new ArrayList<>(4);
        for (int i = 0; i < 4; i++) {
            Vector3f l = PART_INV.transformPosition(new Vector3f(quad[i][0], quad[i][1], quad[i][2])).mul(16F);
            float[] v = Arrays.copyOf(quad[i], 15); // 12..14 — координаты в системе части
            v[12] = l.x;
            v[13] = l.y;
            v[14] = l.z;
            poly.add(v);
        }
        int n = 0;
        for (float cut : CUTS) { // отрезаем всё, что до плоскости cut, остаток режем дальше
            List<float[]>[] parts = split(poly, cut);
            n = fan(parts[0], out, n);
            poly = parts[1];
        }
        return fan(poly, out, n);
    }

    /** Делит выпуклый многоугольник плоскостью sideOf(y) = cut: [0] — до неё, [1] — после. */
    @SuppressWarnings("unchecked")
    private static List<float[]>[] split(List<float[]> poly, float cut) {
        List<float[]> before = new ArrayList<>();
        List<float[]> after = new ArrayList<>();
        int size = poly.size();
        for (int i = 0; i < size; i++) {
            float[] a = poly.get(i);
            float[] b = poly.get((i + 1) % size);
            float da = sideOf(a[13]) - cut;
            float db = sideOf(b[13]) - cut;
            if (da <= 0) before.add(a);
            if (da >= 0) after.add(a);
            if ((da < 0 && db > 0) || (da > 0 && db < 0)) {
                float t = da / (da - db);
                float[] c = new float[15];
                for (int k = 0; k < 15; k++) c[k] = a[k] + (b[k] - a[k]) * t;
                before.add(c);
                after.add(c);
            }
        }
        return new List[]{before, after};
    }

    /** Многоугольник из 3+ вершин → четырёхугольники веером (треугольник — с повтором последней вершины). */
    private static int fan(List<float[]> poly, float[][] out, int n) {
        int last = poly.size() - 1;
        for (int s = 1; s + 1 <= last && n < out.length; s += 2) {
            out[n++] = quad(poly.get(0), poly.get(s), poly.get(s + 1), poly.get(Math.min(s + 2, last)));
        }
        return n;
    }

    private static float[] quad(float[] a, float[] b, float[] c, float[] e) {
        float[][] verts = {a, b, c, e};
        float[] r = new float[48];
        // Нормаль куска поворачивается на угол его середины.
        float mid = 0F;
        for (float[] v : verts) mid += sideOf(v[13]);
        float phi = angleAt(mid / 4F);
        Vector3f normal = PART_INV.transformDirection(new Vector3f(a[9], a[10], a[11]));
        rotate(normal, phi, false);
        PART.transformDirection(normal).normalize();
        for (int k = 0; k < 4; k++) {
            float[] vert = verts[k];
            Vector3f p = new Vector3f(vert[12], vert[13], vert[14]);
            rotate(p, angleAt(sideOf(vert[13])), true);
            PART.transformPosition(p.mul(1F / 16F));
            int o = k * 12;
            r[o] = p.x;
            r[o + 1] = p.y;
            r[o + 2] = p.z;
            System.arraycopy(vert, 3, r, o + 3, 6);
            r[o + 9] = normal.x;
            r[o + 10] = normal.y;
            r[o + 11] = normal.z;
        }
        return r;
    }

    /** Поворот вокруг оси X через сустав — тот же, что BendUtil.applyBendToMatrix (translate · rotateX · translate⁻¹). */
    private static void rotate(Vector3f v, float phi, boolean point) {
        float cos = (float) Math.cos(phi);
        float sin = (float) Math.sin(phi);
        float y = point ? v.y - pivotY : v.y;
        float z = point ? v.z - pivotZ : v.z;
        v.y = cos * y - sin * z + (point ? pivotY : 0F);
        v.z = sin * y + cos * z + (point ? pivotZ : 0F);
    }

    /** Изгиб, который PlayerAnimationLibrary записал в свою «кость» модели игрока (поле pal$имя). null — не нашли. */
    private static Float palBend(Object model, String boneName) {
        if (model == null || boneName == null) {
            return null;
        }
        // Рефлексия кэшируется: метод зовётся на каждую часть тела в каждом кадре.
        java.lang.reflect.Field f = BONES.computeIfAbsent(model.getClass(), c -> new java.util.concurrent.ConcurrentHashMap<>())
                .computeIfAbsent(boneName, b -> findField(model.getClass(), "pal$" + b));
        if (f == NONE) {
            return null;
        }
        try {
            Object bone = f.get(model);
            if (bone == null) {
                return null;
            }
            java.lang.reflect.Field bend = BEND.computeIfAbsent(bone.getClass(), c -> findField(c, "bend"));
            return bend == NONE ? null : bend.getFloat(bone);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    private static java.lang.reflect.Field findField(Class<?> type, String name) {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            try {
                java.lang.reflect.Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException | RuntimeException ignored) {
            }
        }
        return NONE;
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
        boolean on = false;
        try {
            java.lang.reflect.Method getManager = method(state.getClass(), "playerAnimLib$getAnimManager");
            Object manager = getManager == null ? null : getManager.invoke(state);
            java.lang.reflect.Method isActive = manager == null ? null : method(manager.getClass(), "isActive");
            on = isActive != null && (Boolean) isActive.invoke(manager);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
        }
        ACTIVE.put(model, on);
    }

    /** Публичный метод без параметров, с кэшем; null — нет такого. */
    private static java.lang.reflect.Method method(Class<?> type, String name) {
        java.lang.reflect.Method[] m = ANIM.computeIfAbsent(type, c -> new java.lang.reflect.Method[0]);
        for (java.lang.reflect.Method x : m) {
            if (x.getName().equals(name)) return x;
        }
        try {
            java.lang.reflect.Method found = type.getMethod(name);
            java.lang.reflect.Method[] grown = java.util.Arrays.copyOf(m, m.length + 1);
            grown[m.length] = found;
            ANIM.put(type, grown);
            return found;
        } catch (NoSuchMethodException e) {
            return null;
        }
    }
}
