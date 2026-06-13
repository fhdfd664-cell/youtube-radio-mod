package com.devin.ytradio.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.SoundCategory;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Suppresses the background music that the game plays while no world is loaded
 * (the main menu / "creating world" screens), as requested.
 */
public class MenuMusicHandler {

    @SubscribeEvent
    public void onPlaySound(PlaySoundEvent event) {
        if (event.getSound() == null) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null && event.getSound().getCategory() == SoundCategory.MUSIC) {
            event.setResultSound(null);
        }
    }
}
