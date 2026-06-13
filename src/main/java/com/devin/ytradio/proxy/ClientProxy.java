package com.devin.ytradio.proxy;

import com.devin.ytradio.client.KeyHandler;
import com.devin.ytradio.client.MenuMusicHandler;
import com.devin.ytradio.client.gui.GuiRadio;

import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

public class ClientProxy implements IProxy {

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        KeyHandler.init();
    }

    @Override
    public void init(FMLInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(new KeyHandler());
        MinecraftForge.EVENT_BUS.register(new MenuMusicHandler());
    }

    @Override
    public void openRadioGui() {
        Minecraft.getMinecraft().displayGuiScreen(new GuiRadio());
    }
}
