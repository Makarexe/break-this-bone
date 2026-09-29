package com.breakthisbone;

import com.mojang.logging.LogUtils;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;

/**
 * Break this bone! (BTB) — чтобы эмоции Emotecraft сгибали не только ванильный скин,
 * но и то, что на нём надето или нарисовано другими модами.
 * <p>
 * Вся работа — в клиентских миксинах (см. btb.mixins.json и {@link BtbMixinPlugin}),
 * класс нужен, чтобы NeoForge увидел мод, и чтобы написать в лог, что включилось.
 */
@Mod(value = BreakThisBone.MOD_ID, dist = Dist.CLIENT)
public final class BreakThisBone {
    public static final String MOD_ID = "breakthisbone";
    private static final Logger LOGGER = LogUtils.getLogger();

    public BreakThisBone() {
        if (!Integration.PLAYER_ANIMATOR.isLoaded()) {
            LOGGER.info("playerAnimator (Emotecraft) not found, nothing to bend");
            return;
        }
        List<String> active = new ArrayList<>();
        for (Integration integration : Integration.values()) {
            if (integration != Integration.PLAYER_ANIMATOR && integration.isLoaded()) {
                active.add(integration.modId);
            }
        }
        LOGGER.info("Bending enabled for: {}", active.isEmpty() ? "nothing (no supported mods)" : String.join(", ", active));    }
}
