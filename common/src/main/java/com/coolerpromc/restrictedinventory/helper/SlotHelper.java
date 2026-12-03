package com.coolerpromc.restrictedinventory.helper;

import com.coolerpromc.restrictedinventory.config.CommonConfig;
import com.coolerpromc.restrictedinventory.config.util.ItemBans;
import com.coolerpromc.restrictedinventory.config.util.Restriction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class SlotHelper {
    public static boolean mayPlace(Slot slot, ItemStack stack){
        if (slot.container instanceof Inventory inventory && isModifiableSlot(slot)){
            Player player = inventory.player;
            int index = slot.getContainerSlot();

            if (ItemBans.blocks(index, stack)) return false;

            Restriction value = CommonConfig.restrictedSlots(player).get(index);
            if (value != null) return value.matches(stack);
        }
        return true;
    }

    public static boolean isDesignatedSlot(Slot slot, ItemStack stack) {
        if (!isModifiableSlot(slot)) return false;

        Inventory inventory = (Inventory) slot.container;
        Player player = inventory.player;
        int index = slot.getContainerSlot();

        if (ItemBans.blocks(index, stack)) return false;

        Restriction restriction = CommonConfig.restrictedSlots(player).get(index);

        return restriction != null && restriction.matches(stack);
    }

    private static boolean isModifiableSlot(Slot slot) {
        return slot.container instanceof Inventory && slot.getContainerSlot() >= 0 && slot.getContainerSlot() <= 35;
    }
}
