package com.crispyraccoon.emibackpacked.backpack;

import com.crispyraccoon.emibackpacked.Config;
import com.crispyraccoon.emibackpacked.network.BackpackRecipeFillPacket;
import com.mrcrayfish.backpacked.inventory.BackpackInventory;
import com.mrcrayfish.backpacked.inventory.BackpackedInventoryAccess;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class BackpackRecipeFill {
    private BackpackRecipeFill() {
    }

    public static void handle(ServerPlayer player, BackpackRecipeFillPacket packet) {
        if (!Config.ENABLE_INTEGRATION.get()) {
            return;
        }

        AbstractContainerMenu menu = player.containerMenu;
        if (menu.containerId != packet.syncId()) {
            return;
        }

        List<Slot> slots = resolveSlots(menu, packet.slots(), false);
        List<Slot> crafting = resolveSlots(menu, packet.crafting(), true);
        Slot output = packet.output() >= 0 && packet.output() < menu.slots.size() ? menu.slots.get(packet.output()) : null;
        if (slots == null || crafting == null || crafting.size() < packet.stacks().size()) {
            return;
        }

        List<BackpackInventory> backpacks = collectBackpacks(player);

        List<ItemStack> rubble = new ArrayList<>();
        for (Slot slot : crafting) {
            if (slot != null && slot.mayPickup(player) && !slot.getItem().isEmpty()) {
                ItemStack taken = slot.getItem();
                rubble.add(taken.copy());
                slot.set(ItemStack.EMPTY);
                slot.onTake(player, taken);
            }
        }

        try {
            for (int i = 0; i < packet.stacks().size(); i++) {
                ItemStack stack = packet.stacks().get(i);
                if (stack.isEmpty()) {
                    continue;
                }

                int gotten = grabMatching(player, slots, rubble, crafting, backpacks, stack);
                if (gotten != stack.getCount()) {
                    if (gotten > 0) {
                        stack.setCount(gotten);
                        player.getInventory().placeItemBackInInventory(stack);
                    }
                    return;
                }

                Slot craftingSlot = crafting.get(i);
                if (craftingSlot != null && craftingSlot.mayPlace(stack)
                        && stack.getCount() <= craftingSlot.getMaxStackSize(stack)
                        && stack.getCount() <= stack.getMaxStackSize()) {
                    if (!craftingSlot.getItem().isEmpty()) {
                        if (craftingSlot.mayPickup(player)) {
                            ItemStack taken = craftingSlot.getItem();
                            rubble.add(taken.copy());
                            craftingSlot.set(ItemStack.EMPTY);
                            craftingSlot.onTake(player, taken);
                        } else {
                            player.getInventory().placeItemBackInInventory(stack);
                            continue;
                        }
                    }
                    craftingSlot.set(stack);
                } else {
                    player.getInventory().placeItemBackInInventory(stack);
                }
            }

            if (output != null) {
                if (packet.action() == 1) {
                    menu.clicked(output.index, 0, ClickType.PICKUP, player);
                } else if (packet.action() == 2) {
                    menu.clicked(output.index, 0, ClickType.QUICK_MOVE, player);
                }
            }
        } finally {
            for (ItemStack stack : rubble) {
                player.getInventory().placeItemBackInInventory(stack);
            }
            menu.broadcastChanges();
        }
    }

    private static List<BackpackInventory> collectBackpacks(ServerPlayer player) {
        BackpackedInventoryAccess access = (BackpackedInventoryAccess) player;
        int count = access.backpacked$GetBackpackInventoryCount();
        List<BackpackInventory> result = new ArrayList<>(Math.max(0, count));
        for (int i = 0; i < count; i++) {
            BackpackInventory backpack = access.backpacked$GetBackpackInventory(i);
            if (backpack != null) {
                result.add(backpack);
            }
        }
        return result;
    }

    private static List<Slot> resolveSlots(AbstractContainerMenu menu, List<Integer> slotIds, boolean allowMinusOne) {
        List<Slot> result = new ArrayList<>(slotIds.size());
        for (int id : slotIds) {
            if (id < 0) {
                if (allowMinusOne) {
                    result.add(null);
                } else {
                    return null;
                }
            } else if (id < menu.slots.size()) {
                result.add(menu.slots.get(id));
            } else {
                return null;
            }
        }
        return result;
    }

    private static int grabMatching(ServerPlayer player, List<Slot> slots, List<ItemStack> rubble,
                                    List<Slot> crafting, List<BackpackInventory> backpacks, ItemStack stack) {
        int amount = stack.getCount();
        int grabbed = 0;

        for (int i = 0; i < rubble.size(); i++) {
            if (grabbed >= amount) {
                return grabbed;
            }
            ItemStack r = rubble.get(i);
            if (ItemStack.isSameItemSameComponents(stack, r)) {
                int wanted = amount - grabbed;
                if (r.getCount() <= wanted) {
                    grabbed += r.getCount();
                    rubble.remove(i);
                    i--;
                } else {
                    grabbed = amount;
                    r.shrink(wanted);
                }
            }
        }

        for (Slot slot : slots) {
            if (grabbed >= amount) {
                return grabbed;
            }
            if (crafting.contains(slot) || !slot.mayPickup(player)) {
                continue;
            }
            ItemStack st = slot.getItem();
            if (ItemStack.isSameItemSameComponents(stack, st)) {
                int wanted = amount - grabbed;
                ItemStack taken = st.copy();
                if (st.getCount() <= wanted) {
                    grabbed += st.getCount();
                    slot.set(ItemStack.EMPTY);
                } else {
                    grabbed = amount;
                    st.shrink(wanted);
                }
                slot.onTake(player, taken);
            }
        }

        for (BackpackInventory backpack : backpacks) {
            if (grabbed >= amount) {
                break;
            }
            for (int i = 0; i < backpack.getContainerSize(); i++) {
                if (grabbed >= amount) {
                    break;
                }
                ItemStack st = backpack.getItem(i);
                if (!st.isEmpty() && ItemStack.isSameItemSameComponents(stack, st)) {
                    int wanted = amount - grabbed;
                    ItemStack removed = backpack.removeItem(i, Math.min(wanted, st.getCount()));
                    grabbed += removed.getCount();
                    backpack.saveItemsToStack();
                }
            }
        }

        return grabbed;
    }
}
