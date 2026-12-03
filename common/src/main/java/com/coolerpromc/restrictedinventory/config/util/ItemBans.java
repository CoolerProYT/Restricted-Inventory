package com.coolerpromc.restrictedinventory.config.util;

import com.coolerpromc.restrictedinventory.Constants;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;
import java.util.Map;
import java.util.Optional;

public final class ItemBans {
    private static volatile Map<String, ItemBan> local = Map.of();
    private static volatile @Nullable Map<String, ItemBan> remote = null;

    private ItemBans() {
    }

    public static void setLocal(Map<String, ItemBan> bans) {
        local = Map.copyOf(bans);
    }

    public static void setRemote(Map<String, ItemBan> bans) {
        remote = Map.copyOf(bans);
    }

    public static Map<String, ItemBan> all() {
        Map<String, ItemBan> synced = remote;
        return synced != null ? synced : local;
    }

    public static boolean blocks(int slot, ItemStack stack, RegistryAccess registries) {
        return blocking(slot, stack, registries).isPresent();
    }

    /** The name of the first ban that keeps the stack out of the slot, for anything that wants to say why. */
    public static Optional<String> blocking(int slot, ItemStack stack, RegistryAccess registries) {
        if (stack.isEmpty()) return Optional.empty();

        for (Map.Entry<String, ItemBan> entry : all().entrySet()) {
            if (entry.getValue().blocks(slot, stack, registries)) return Optional.of(entry.getKey());
        }
        return Optional.empty();
    }

    public static void validate(Map<String, ItemBan> bans) {
        bans.forEach((name, ban) -> {
            for (Restriction entry : ban.entries()) {
                if (entry instanceof GroupEntry group && RestrictionGroups.get(group.group()).isEmpty()) {
                    Constants.LOGGER.warn("Item ban '{}' references unknown group {}; that entry bans nothing. Known groups: {}", name, group.group(), RestrictionGroups.all().keySet());
                }
            }
        });
    }
}
