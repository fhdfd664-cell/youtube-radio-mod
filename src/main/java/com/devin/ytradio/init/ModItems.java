package com.devin.ytradio.init;

import com.devin.ytradio.Reference;
import com.devin.ytradio.item.ItemRadio;

import net.minecraft.item.Item;
import net.minecraftforge.fml.common.registry.GameRegistry;

@GameRegistry.ObjectHolder(Reference.MODID)
public class ModItems {

    @GameRegistry.ObjectHolder("radio")
    public static Item RADIO;

    public static ItemRadio createRadio() {
        return new ItemRadio();
    }
}
