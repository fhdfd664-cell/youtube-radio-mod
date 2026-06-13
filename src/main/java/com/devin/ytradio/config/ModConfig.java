package com.devin.ytradio.config;

import com.devin.ytradio.Reference;

import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Config(modid = Reference.MODID, name = Reference.MODID)
public class ModConfig {

    @Config.Name("Server URL")
    @Config.Comment("Address of the YouTube relay server (it downloads audio from YouTube and streams raw PCM to the mod).")
    public static String serverUrl = "http://localhost:8080";

    @Config.Name("Stations")
    @Config.Comment("Preset radio stations. Format per line: Name|YouTubeURL")
    public static String[] stations = new String[] {
        "Lo-Fi Radio|https://www.youtube.com/watch?v=XJw6Yah5ALk&list=RDXJw6Yah5ALk&start_radio=1",
        "Default Station|https://www.youtube.com/watch?v=jfKfPfyJRdk"
    };

    @Config.Name("Default Station")
    @Config.Comment("Index of the station that plays when you just 'turn on' the radio.")
    @Config.RangeInt(min = 0)
    public static int defaultStation = 0;

    @Config.Name("Volume")
    @Config.Comment("Playback volume from 0.0 (mute) to 1.0 (max).")
    @Config.RangeDouble(min = 0.0, max = 1.0)
    public static double volume = 0.8;

    @Config.Name("Repeat")
    @Config.Comment("If true, the current track restarts automatically when it ends.")
    public static boolean repeat = false;

    @Config.Name("Connect Timeout (ms)")
    @Config.RangeInt(min = 1000, max = 120000)
    public static int connectTimeoutMs = 15000;

    public static void save() {
        ConfigManager.sync(Reference.MODID, Config.Type.INSTANCE);
    }

    @Mod.EventBusSubscriber(modid = Reference.MODID)
    public static class EventHandler {
        @SubscribeEvent
        public static void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
            if (event.getModID().equals(Reference.MODID)) {
                ConfigManager.sync(Reference.MODID, Config.Type.INSTANCE);
            }
        }
    }
}
