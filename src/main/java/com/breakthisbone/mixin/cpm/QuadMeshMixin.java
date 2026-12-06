package com.breakthisbone.mixin.cpm;

import com.breakthisbone.cpm.CpmBend;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tom.cpl.render.VertexBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Кубы CPM — это QuadMesh; перед записью каждой вершины сгибаем её, если у части есть изгиб. */
@Mixin(targets = "com.tom.cpm.shared.model.render.BoxRender$QuadMesh", remap = false)
public class QuadMeshMixin {
    @WrapOperation(method = "draw", at = @At(value = "INVOKE",
            target = "Lcom/tom/cpl/render/VertexBuffer;addVertex(FFFFFFFFFFFF)V"), remap = false)
    private void btb$bend(VertexBuffer buffer, float x, float y, float z, float r, float g, float b, float a,
                          float u, float v, float nx, float ny, float nz, Operation<Void> original) {
        if (CpmBend.active()) {
            float[] p = {x, y, z};
            float[] n = {nx, ny, nz};
            CpmBend.applyNormal(p, n);
            CpmBend.apply(p);
            original.call(buffer, p[0], p[1], p[2], r, g, b, a, u, v, n[0], n[1], n[2]);
        } else {
            original.call(buffer, x, y, z, r, g, b, a, u, v, nx, ny, nz);
        }
    }
}
