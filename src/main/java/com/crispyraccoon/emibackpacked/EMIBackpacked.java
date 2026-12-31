package com.crispyraccoon.emibackpacked;

import com.mojang.logging.LogUtils;
import com.crispyraccoon.emibackpacked.network.BackpackNetwork;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(EMIBackpacked.MODID)
public class EMIBackpacked {
    public static final String MODID = "emibackpacked";
    public static final Logger LOGGER = LogUtils.getLogger();

    public EMIBackpacked(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(BackpackNetwork::register);
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }
}
