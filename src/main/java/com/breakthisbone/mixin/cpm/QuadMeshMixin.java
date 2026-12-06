package com.breakthisbone.mixin.cpm;

import com.breakthisbone.cpm.CpmBend;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tom.cpl.render.VertexBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Кубы CPM — это QuadMesh: каждая грань уходит четырьмя вызовами addVertex подряд. Пока у части есть изгиб,
 * копим 4 вершины и отдаём грань в {@link CpmBend#emitQuad}: она может разрезать её по суставу на несколько.
 */
@Mixin(targets = "com.tom.cpm.shared.model.render.BoxRender$QuadMesh", remap = false)
public class QuadMeshMixin {
    @Unique
    private static final ThreadLocal<float[][]> btb$quad = ThreadLocal.withInitial(() -> new float[4][12]);
    @Unique
    private static final ThreadLocal<int[]> btb$count = ThreadLocal.withInitial(() -> new int[1]);

    @WrapOperation(method = "draw", at = @At(value = "INVOKE",
            target = "Lcom/tom/cpl/render/VertexBuffer;addVertex(FFFFFFFFFFFF)V"), remap = false)
    private void btb$bend(VertexBuffer buffer, float x, float y, float z, float r, float g, float b, float a,
                          float u, float v, float nx, float ny, float nz, Operation<Void> original) {
        int[] count = btb$count.get();
        if (!CpmBend.active()) {
            count[0] = 0;
            original.call(buffer, x, y, z, r, g, b, a, u, v, nx, ny, nz);
            return;
        }
        float[][] quad = btb$quad.get();
        float[] vert = quad[count[0]];
        vert[0] = x; vert[1] = y; vert[2] = z;
        vert[3] = r; vert[4] = g; vert[5] = b; vert[6] = a;
        vert[7] = u; vert[8] = v;
        vert[9] = nx; vert[10] = ny; vert[11] = nz;
        if (++count[0] < 4) {
            return;
        }
        count[0] = 0;
        float[][] out = new float[8][];
        int n = CpmBend.emitQuad(quad, out);
        for (int q = 0; q < n; q++) {
            float[] o = out[q];
            for (int k = 0; k < 48; k += 12) {
                original.call(buffer, o[k], o[k + 1], o[k + 2], o[k + 3], o[k + 4], o[k + 5], o[k + 6],
                        o[k + 7], o[k + 8], o[k + 9], o[k + 10], o[k + 11]);
            }
        }
    }
}
