package com.coolerpromc.restrictedinventory.config.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public record ItemBan(List<Restriction> entries, Optional<Set<Integer>> allowedSlots, Optional<Set<Integer>> bannedSlots) {
    public static final Codec<List<Restriction>> ENTRIES_CODEC = Restriction.CODEC.listOf().validate(
        entries -> entries.isEmpty() ? DataResult.error(() -> "An item ban must contain at least one entry") : DataResult.success(entries)
    );

    public static final Codec<ItemBan> CODEC = RecordCodecBuilder.<ItemBan>create(i -> i.group(
        ENTRIES_CODEC.fieldOf("entries").forGetter(ItemBan::entries),
        RestrictionCodecs.strictOptionalField(RestrictionCodecs.SLOT_SET, "allowedSlots").forGetter(ItemBan::allowedSlots),
        RestrictionCodecs.strictOptionalField(RestrictionCodecs.SLOT_SET, "bannedSlots").forGetter(ItemBan::bannedSlots)
    ).apply(i, ItemBan::new)).validate(
        ban -> ban.allowedSlots().isEmpty() && ban.bannedSlots().isEmpty()
            ? DataResult.error(() -> "An item ban must name 'allowedSlots', 'bannedSlots', or both")
            : DataResult.success(ban)
    );

    public static final Codec<Map<String, ItemBan>> CONFIG_CODEC = Codec.unboundedMap(Codec.STRING, CODEC);

    public static final StreamCodec<ByteBuf, ItemBan> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC, NbtAccounter::defaultQuota);

    public boolean matches(ItemStack stack, RegistryAccess registries) {
        for (Restriction entry : entries) {
            if (entry.matches(stack, registries)) return true;
        }
        return false;
    }

    public boolean allows(int slot) {
        if (allowedSlots.isPresent() && !allowedSlots.get().contains(slot)) return false;

        return bannedSlots.map(slots -> !slots.contains(slot)).orElse(true);
    }

    public boolean blocks(int slot, ItemStack stack, RegistryAccess registries) {
        return !allows(slot) && matches(stack, registries);
    }
}
