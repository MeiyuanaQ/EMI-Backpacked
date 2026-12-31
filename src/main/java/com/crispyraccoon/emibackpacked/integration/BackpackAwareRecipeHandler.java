package com.crispyraccoon.emibackpacked.integration;

import com.crispyraccoon.emibackpacked.backpack.BackpackClientCache;
import com.crispyraccoon.emibackpacked.network.BackpackNetwork;
import com.crispyraccoon.emibackpacked.network.BackpackRecipeFillPacket;
import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.api.recipe.handler.StandardRecipeHandler;
import dev.emi.emi.registry.EmiRecipeFiller;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class BackpackAwareRecipeHandler implements StandardRecipeHandler<AbstractContainerMenu> {
    private final StandardRecipeHandler<AbstractContainerMenu> delegate;

    @SuppressWarnings("unchecked")
    public BackpackAwareRecipeHandler(StandardRecipeHandler<?> delegate) {
        this.delegate = (StandardRecipeHandler<AbstractContainerMenu>) delegate;
    }

    @Override
    public List<Slot> getInputSources(AbstractContainerMenu handler) {
        return delegate.getInputSources(handler);
    }

    @Override
    public List<Slot> getCraftingSlots(AbstractContainerMenu handler) {
        return delegate.getCraftingSlots(handler);
    }

    @Override
    public List<Slot> getCraftingSlots(EmiRecipe recipe, AbstractContainerMenu handler) {
        return delegate.getCraftingSlots(recipe, handler);
    }

    @Override
    public Slot getOutputSlot(AbstractContainerMenu handler) {
        return delegate.getOutputSlot(handler);
    }

    @Override
    public boolean supportsRecipe(EmiRecipe recipe) {
        return delegate.supportsRecipe(recipe);
    }

    @Override
    public boolean alwaysDisplaySupport(EmiRecipe recipe) {
        return delegate.alwaysDisplaySupport(recipe);
    }

    @Override
    public EmiPlayerInventory getInventory(AbstractContainerScreen<AbstractContainerMenu> screen) {
        return delegate.getInventory(screen);
    }

    @Override
    public boolean canCraft(EmiRecipe recipe, EmiCraftContext<AbstractContainerMenu> context) {
        return delegate.canCraft(recipe, context);
    }

    @Override
    public boolean craft(EmiRecipe recipe, EmiCraftContext<AbstractContainerMenu> context) {
        AbstractContainerScreen<AbstractContainerMenu> screen = context.getScreen();
        AbstractContainerMenu menu = screen.getMenu();
        List<Slot> sourceSlots = delegate.getInputSources(menu);
        List<Slot> craftingSlots = delegate.getCraftingSlots(recipe, menu);
        Slot outputSlot = delegate.getOutputSlot(menu);

        List<ItemStack> backpackStacks = BackpackClientCache.getAllStacks();

        StandardRecipeHandler<AbstractContainerMenu> backpackAwareSources = new StandardRecipeHandler<>() {
            @Override
            public List<Slot> getInputSources(AbstractContainerMenu handler) {
                List<Slot> combined = new ArrayList<>(sourceSlots.size() + backpackStacks.size());
                combined.addAll(sourceSlots);
                combined.addAll(createBackpackSlots(backpackStacks));
                return combined;
            }

            @Override
            public List<Slot> getCraftingSlots(AbstractContainerMenu handler) {
                return craftingSlots;
            }

            @Override
            public List<Slot> getCraftingSlots(EmiRecipe recipe, AbstractContainerMenu handler) {
                return craftingSlots;
            }

            @Override
            public Slot getOutputSlot(AbstractContainerMenu handler) {
                return outputSlot;
            }

            @Override
            public boolean supportsRecipe(EmiRecipe recipe) {
                return true;
            }
        };

        List<ItemStack> stacks = EmiRecipeFiller.getStacks(backpackAwareSources, recipe, screen, context.getAmount());
        if (stacks == null) {
            return false;
        }

        Minecraft.getInstance().setScreen(screen);
        int action = switch (context.getDestination()) {
            case NONE -> 0;
            case CURSOR -> 1;
            case INVENTORY -> 2;
        };
        BackpackNetwork.sendToServer(new BackpackRecipeFillPacket(menu.containerId, action, slotIds(sourceSlots),
                slotIdsAllowMinusOne(craftingSlots), outputSlot == null ? -1 : outputSlot.index, stacks));
        return true;
    }

    private static List<Slot> createBackpackSlots(List<ItemStack> stacks) {
        List<Slot> slots = new ArrayList<>(stacks.size());
        for (ItemStack stack : stacks) {
            SimpleContainer container = new SimpleContainer(1);
            container.setItem(0, stack.copy());
            slots.add(new Slot(container, 0, 0, 0));
        }
        return slots;
    }

    private static List<Integer> slotIds(List<Slot> slots) {
        List<Integer> ids = new ArrayList<>(slots.size());
        for (Slot slot : slots) {
            ids.add(slot.index);
        }
        return ids;
    }

    private static List<Integer> slotIdsAllowMinusOne(List<Slot> slots) {
        List<Integer> ids = new ArrayList<>(slots.size());
        for (Slot slot : slots) {
            ids.add(slot == null ? -1 : slot.index);
        }
        return ids;
    }
}
