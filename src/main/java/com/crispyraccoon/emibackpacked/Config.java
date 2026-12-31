package com.crispyraccoon.emibackpacked;

import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue ENABLE_INTEGRATION = BUILDER
            .comment("Whether the EMI backpack integration is enabled.")
            .define("enableIntegration", true);

    public static final ModConfigSpec.BooleanValue DEBUG_LOG = BUILDER
            .comment("Whether to log backpack snapshot and transfer debug information.")
            .define("debugLog", false);

    public static final ModConfigSpec.IntValue NAVIGATION_COOLDOWN_MS = BUILDER
            .comment("Minimum interval between backpack screen wheel page switches, in milliseconds.")
            .defineInRange("navigationCooldownMs", 100, 1, 1000);

    static final ModConfigSpec SPEC = BUILDER.build();
}
