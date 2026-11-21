package com.npstra.stressball.proxy;

import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

public class ClientProxy extends CommonProxy {
    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);
    }

    // Item models are registered by ClientEventHandler. They used to be registered here as well;
    // both handlers ran on ModelRegistryEvent and set the same two model locations, so one of
    // them was pure duplication.
}
