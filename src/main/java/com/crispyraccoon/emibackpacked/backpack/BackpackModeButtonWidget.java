package com.crispyraccoon.emibackpacked.backpack;

import dev.emi.emi.screen.widget.SizedButtonWidget;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public final class BackpackModeButtonWidget extends SizedButtonWidget {
    public BackpackModeButtonWidget(BooleanSupplier active, Button.OnPress onPress,
                                    Supplier<List<Component>> text) {
        super(0, 0, 16, 16, 0, 0, active, onPress, () -> 0, text);
    }
}
