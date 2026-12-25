package com.constelarium;

import com.constelarium.net.Net;
import com.constelarium.registry.ModRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(Constelarium.ID)
public class Constelarium {
    public static final String ID = "constelarium";

    public static ResourceLocation id(String path) { return new ResourceLocation(ID, path); }

    public Constelarium() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModRegistry.register(bus);
        Net.register();
    }
}
