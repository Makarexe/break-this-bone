package com.breakthisbone;

import com.mojang.logging.LogUtils;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/**
 * Break this bone! (BTB) — чтобы эмоции Emotecraft сгибали не только ванильный скин, но и
 * модели Customizable Player Models. Вся работа — в клиентских миксинах (см. btb.mixins.json и
 * {@link BtbMixinPlugin}); класс нужен, чтобы NeoForge увидел мод и чтобы написать в лог, что включилось.
 */
@Mod(value = BreakThisBone.MOD_ID, dist = Dist.CLIENT)
public final class BreakThisBone {
    public static final String MOD_ID = "breakthisbone";
    private static final Logger LOGGER = LogUtils.getLogger();

    public BreakThisBone() {
        if (System.getProperty("btb.debug") != null) {
            com.breakthisbone.debug.BtbDebug.init();
        }
        LOGGER.info("CPM bending {}", BtbMixinPlugin.cpmBendingAvailable() ? "enabled" : "disabled (needs cpm, player_animation_library, bendable_cuboids)");
    }
}
