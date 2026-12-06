package com.breakthisbone.mixin.cpm;

import com.breakthisbone.cpm.CpmBend;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Запоминаем, идёт ли сейчас анимация у этой модели. После конца эмоции PlayerAnimationLibrary
 * перестаёт обновлять свои кости, и в них остаётся последний изгиб — без этого флага модель так и
 * оставалась бы согнутой.
 */
@Mixin(PlayerModel.class)
public class PlayerModelActiveMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("HEAD"))
    private void btb$rememberActive(AvatarRenderState state, CallbackInfo ci) {
        CpmBend.setActive(this, state);
    }
}
