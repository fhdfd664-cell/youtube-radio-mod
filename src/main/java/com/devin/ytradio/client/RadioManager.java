package com.devin.ytradio.client;

import com.devin.ytradio.config.ModConfig;

/**
 * Client-side singleton that owns the currently playing {@link RadioPlayer}.
 */
public final class RadioManager {

    private static RadioPlayer player;
    private static String currentName = "";

    private RadioManager() {}

    public static synchronized void play(String name, String youtubeUrl) {
        stop();
        currentName = name;
        player = new RadioPlayer(
            ModConfig.serverUrl,
            youtubeUrl,
            (float) ModConfig.volume,
            ModConfig.repeat,
            ModConfig.connectTimeoutMs
        );
        player.start();
    }

    public static synchronized void stop() {
        if (player != null) {
            player.stopPlayback();
            player = null;
        }
        currentName = "";
    }

    public static boolean isPlaying() {
        return player != null && player.isAlive();
    }

    public static boolean isPaused() {
        return player != null && player.isPaused();
    }

    public static void setPaused(boolean paused) {
        if (player != null) {
            player.setPaused(paused);
        }
    }

    public static void togglePause() {
        if (player != null) {
            player.setPaused(!player.isPaused());
        }
    }

    public static void setVolume(float volume) {
        if (player != null) {
            player.setVolume(volume);
        }
    }

    public static void setRepeat(boolean repeat) {
        if (player != null) {
            player.setRepeat(repeat);
        }
    }

    public static String getStatus() {
        return player != null ? player.getStatus() : "Idle";
    }

    public static String getCurrentName() {
        return currentName;
    }
}
