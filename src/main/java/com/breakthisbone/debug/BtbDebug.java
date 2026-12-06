package com.breakthisbone.debug;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** ТОЛЬКО ДЛЯ РАЗРАБОТКИ (-Dbtb.debug=1): сам создаёт мир, взлетает и ставит камеру сбоку от игрока. В релиз не попадает. */
public final class BtbDebug {
    private static boolean worldRequested;
    private static boolean applied;
    private static int ticks;
    private static float offset = 90.0F;
    private static float pitch = 35.0F;

    private BtbDebug() {
    }

    public static void init() {
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> tick());
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            if (!worldRequested && mc.gui.screen() != null && mc.gui.screen().getClass().getSimpleName().equals("TitleScreen")) {
                worldRequested = true;
                mc.createWorldOpenFlows().createFreshLevel("btbdebug" + System.currentTimeMillis(),
                        new LevelSettings("btbdebug", GameType.CREATIVE, new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true,
                                WorldDataConfiguration.DEFAULT),
                        WorldOptions.defaultWithRandomSeed(), WorldPresets::createNormalWorldDimensions, mc.gui.screen());
            }
            return;
        }
        ticks++;
        if (applied) {
            if (ticks % 20 == 0) {
                try {
                    offset = Float.parseFloat(java.nio.file.Files.readString(java.nio.file.Path.of("btb-yaw.txt")).trim());
                    pitch = Float.parseFloat(java.nio.file.Files.readString(java.nio.file.Path.of("btb-pitch.txt")).trim());
                } catch (Exception ignored) {
                }
            }
            mc.player.setXRot(pitch);
            float yaw = mc.player.getYRot() + offset; // тело под углом к камере; значение читается из btb-yaw.txt
            mc.player.yBodyRot = yaw;
            mc.player.yHeadRot = yaw;
            mc.player.yHeadRotO = yaw;
            mc.player.yBodyRotO = yaw;
            if (ticks == 1500) {
                try {
                    Class.forName("io.github.kosmx.emotes.api.events.client.ClientEmoteAPI").getMethod("stopEmote").invoke(null);
                    System.out.println("BTBEMOTE stopped");
                } catch (Throwable t) {
                    t.printStackTrace();
                }
            }
            return;
        }
        if (ticks < 100) {
            return;
        }
        applied = true;
        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        mc.options.fov().set(30);
        playEmote(System.getProperty("btb.emote", "Mystery"));
        if (mc.getSingleplayerServer() != null) {
            mc.getSingleplayerServer().execute(() -> {
                var sp = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0);
                sp.teleportTo(sp.getX(), sp.getY() + 60, sp.getZ());
                sp.getAbilities().flying = true;
                sp.onUpdateAbilities();
            });
        }
    }

    /** Ищет эмоцию Emotecraft по куску имени и играет её (через рефлексию, чтобы не тянуть API в компиляцию). */
    private static void playEmote(String part) {
        try {
            Class<?> api = Class.forName("io.github.kosmx.emotes.api.events.client.ClientEmoteAPI");
            var list = (java.util.Collection<?>) api.getMethod("clientEmoteList").invoke(null);
            System.out.println("BTBEMOTE loaded=" + list.size());
            for (Object anim : list) {
                String text = String.valueOf(anim);
                Object name = null;
                try {
                    Object data = anim.getClass().getMethod("data").invoke(anim);
                    name = data.getClass().getMethod("name").invoke(data);
                } catch (Exception ignored) {
                }
                if (String.valueOf(name).contains(part) || text.contains(part)) {
                    System.out.println("BTBEMOTE playing " + name);
                    api.getMethod("playEmote", Class.forName("com.zigythebird.playeranimcore.animation.Animation")).invoke(null, anim);
                    return;
                }
            }
            System.out.println("BTBEMOTE not found: " + part);
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }
}
