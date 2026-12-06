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
    private static String emote = "";
    private static float distance = 6.0F;

    private BtbDebug() {
    }

    public static void init() {
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> tick());
        // поворачиваем только отрисовку тела: камера остаётся сзади, а игрок виден под углом offset
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent.class, e -> {
            if (applied) e.setDistance(distance);
        });
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.RenderLivingEvent.Pre.class, e -> {
            if (applied) e.getRenderState().bodyRot += offset;
        });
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
                    try { distance = Float.parseFloat(java.nio.file.Files.readString(java.nio.file.Path.of("btb-dist.txt")).trim()); } catch (Exception ignored) { }
                    try { com.breakthisbone.cpm.CpmBend.debugForce = Float.parseFloat(java.nio.file.Files.readString(java.nio.file.Path.of("btb-force.txt")).trim()); } catch (Exception ignored) { }
                    String em = java.nio.file.Files.readString(java.nio.file.Path.of("btb-emote.txt")).trim();
                    if (!em.equals(emote)) { emote = em; playEmote(em); }
                } catch (Exception ignored) {
                }
            }
            mc.player.setXRot(pitch);
            if (ticks == 15000) {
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
