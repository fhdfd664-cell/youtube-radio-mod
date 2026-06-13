package com.devin.ytradio.client;

import org.lwjgl.input.Keyboard;

import com.devin.ytradio.client.gui.GuiRadio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;

public class KeyHandler {

    public static KeyBinding openRadio;

    public static void init() {
        openRadio = new KeyBinding("key.ytradio.open", Keyboard.KEY_R, "key.categories.ytradio");
        ClientRegistry.registerKeyBinding(openRadio);
    }

    @SubscribeEvent
    public void onKeyInput(InputEvent.KeyInputEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (openRadio != null && openRadio.isPressed() && mc.currentScreen == null) {
            mc.displayGuiScreen(new GuiRadio());
        }
    }
}
