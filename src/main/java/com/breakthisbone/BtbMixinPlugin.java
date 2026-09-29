package com.breakthisbone;

import net.neoforged.fml.loading.FMLLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Включает интеграции только для тех модов, что реально стоят в сборке.
 * <p>
 * Все моды, к которым BTB — аддон, необязательные: без Weaver's Paradise не применяются
 * миксины из {@code mixin.weavers}, без Figura — из {@code mixin.figura}. Без playerAnimator
 * (он приходит вместе с Emotecraft) сгибать нечего, и не применяется ничего.
 * Миксины к отсутствующему моду даже не загружаются, поэтому ни ошибок, ни
 * «установите такой-то мод» не будет.
 */
public final class BtbMixinPlugin implements IMixinConfigPlugin {
    private static final String MIXIN_PACKAGE = "com.breakthisbone.mixin.";

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (!isLoaded(Integration.PLAYER_ANIMATOR)) {
            return false;
        }
        for (Integration integration : Integration.values()) {
            if (integration.mixinSubpackage != null
                    && mixinClassName.startsWith(MIXIN_PACKAGE + integration.mixinSubpackage + ".")) {
                return isLoaded(integration);
            }
        }
        return true;
    }

    static boolean isLoaded(Integration integration) {
        return FMLLoader.getLoadingModList().getModFileById(integration.modId) != null;
    }

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
