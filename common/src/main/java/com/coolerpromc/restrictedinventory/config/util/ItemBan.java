package com.coolerpromc.restrictedinventory.config.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The mirror image of a restricted slot: instead of saying what one slot accepts, a ban says where a
 * matching item is allowed to sit. Slots a ban keeps the item out of stay open to every other item.
 */
public record ItemBan(List<Restriction> entries, Optional<Set<Integer>> allowedSlots, Optional<Set<Integer>> bannedSlots) {
    public static final Codec<List<Restriction>> ENTRIES_CODEC = ExtraCodecs.validate(
        Restriction.CODEC.listOf(),
        entries -> entries.isEmpty() ? DataResult.error(() -> "An item ban must contain at least one entry") : DataResult.success(entries)
    );

    public static final Codec<ItemBan> CODEC = ExtraCodecs.validate(
        RecordCodecBuilder.create(i -> i.group(
            ENTRIES_CODEC.fieldOf("entries").forGetter(ItemBan::entries),
            RestrictionCodecs.strictOptionalField(RestrictionCodecs.SLOT_SET, "allowedSlots").forGetter(ItemBan::allowedSlots),
            RestrictionCodecs.strictOptionalField(RestrictionCodecs.SLOT_SET, "bannedSlots").forGetter(ItemBan::bannedSlots)
        ).apply(i, ItemBan::new)),
        ban -> ban.allowedSlots().isEmpty() && ban.bannedSlots().isEmpty()
            ? DataResult.error(() -> "An item ban must name 'allowedSlots', 'bannedSlots', or both")
            : DataResult.success(ban)
    );

    public static final Codec<Map<String, ItemBan>> CONFIG_CODEC = Codec.unboundedMap(Codec.STRING, CODEC);

    public boolean matches(ItemStack stack) {
        for (Restriction entry : entries) {
            if (entry.matches(stack)) return true;
        }
        return false;
    }

    /** Whether this ban leaves the slot open to the items it covers. Slots it does not cover are never its business. */
    public boolean allows(int slot) {
        if (allowedSlots.isPresent() && !allowedSlots.get().contains(slot)) return false;

        return bannedSlots.map(slots -> !slots.contains(slot)).orElse(true);
    }

    public boolean blocks(int slot, ItemStack stack) {
        return !allows(slot) && matches(stack);
    }
}
