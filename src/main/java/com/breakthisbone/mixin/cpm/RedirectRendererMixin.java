package com.breakthisbone.mixin.cpm;

import com.breakthisbone.cpm.CpmBend;
import com.tom.cpl.math.MatrixStack;
import com.tom.cpl.render.VBuffers;
import com.tom.cpm.shared.model.RenderedCube;
import com.tom.cpm.shared.model.PlayerModelParts;
import com.tom.cpm.shared.model.RootModelElement;
import com.tom.cpm.shared.model.render.ModelRenderManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Корень части тела CPM отрисовывается с матрицей этой части. Запоминаем её и ванильную часть
 * (из неё берётся изгиб) на время отрисовки кубов.
 */
@Mixin(value = ModelRenderManager.RedirectRenderer.class, remap = false)
public interface RedirectRendererMixin {
    @Inject(method = "render(Lcom/tom/cpm/shared/model/RenderedCube;Lcom/tom/cpl/math/MatrixStack;Lcom/tom/cpl/render/VBuffers;FFFFZZ)V",
            at = @At("HEAD"), remap = false)
    private void btb$begin(RenderedCube elem, MatrixStack stack, VBuffers buf, float r, float g, float b, float a,
                           boolean doRenderRoot, boolean doRenderElems, CallbackInfo ci) {
        if (elem instanceof RootModelElement) {
            var self = (ModelRenderManager.RedirectRenderer<?>) this;
            CpmBend.begin(self.getParent(), stack, self.getHolder().model, CpmBend.boneName(self.getPart()));
        }
    }

    @Inject(method = "render(Lcom/tom/cpm/shared/model/RenderedCube;Lcom/tom/cpl/math/MatrixStack;Lcom/tom/cpl/render/VBuffers;FFFFZZ)V",
            at = @At("RETURN"), remap = false)
    private void btb$end(RenderedCube elem, MatrixStack stack, VBuffers buf, float r, float g, float b, float a,
                         boolean doRenderRoot, boolean doRenderElems, CallbackInfo ci) {
        if (elem instanceof RootModelElement) {
            CpmBend.end();
        }
    }

}
