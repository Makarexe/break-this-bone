package com.breakthisbone;

import net.neoforged.fml.loading.FMLLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Миксины к CPM применяются только если в сборке есть CPM и всё, что нужно для изгиба
 * (PlayerAnimationLibrary от Emotecraft и Bendable Cuboids). Иначе мод ничего не делает и не падает.
 */
public final class BtbMixinPlugin implements IMixinConfigPlugin {
    static boolean has(String modId) {
        return FMLLoader.getCurrent().getLoadingModList().getModFileById(modId) != null;
    }

    static boolean cpmBendingAvailable() {
        return has("cpm") && has("player_animation_library") && has("bendable_cuboids");
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return cpmBendingAvailable();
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
