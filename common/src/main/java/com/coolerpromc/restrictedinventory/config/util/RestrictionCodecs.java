package com.coolerpromc.restrictedinventory.config.util;

import com.coolerpromc.restrictedinventory.Constants;
import com.mojang.datafixers.util.Either;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public final class RestrictionCodecs {
    public static final Codec<String> ITEM_OR_TAG_ID = ExtraCodecs.validate(Codec.STRING, RestrictionCodecs::validateItemOrTagId);
    public static final Codec<String> ITEM_ID = ExtraCodecs.validate(Codec.STRING, RestrictionCodecs::validateItemId);
    public static final Codec<ResourceLocation> GROUP_ID = Codec.STRING.comapFlatMap(RestrictionCodecs::parseGroupId, ResourceLocation::toString);
    public static final Codec<String> SLOT_INDEX = ExtraCodecs.validate(Codec.STRING, RestrictionCodecs::validateSlotIndex);
    public static final MapCodec<Optional<CompoundTag>> NBT_FIELD = Codec.mapPair(
        CompoundTag.CODEC.optionalFieldOf("tag"),
        CompoundTag.CODEC.optionalFieldOf("nbt")
    ).xmap(
        pair -> pair.getFirst().isPresent() ? pair.getFirst() : pair.getSecond(),
        tag -> Pair.of(tag, Optional.empty())
    );

    private static final Codec<Set<Integer>> SLOT_SPEC = Codec.either(Codec.INT, Codec.STRING).comapFlatMap(
        value -> value.map(RestrictionCodecs::slotIndex, RestrictionCodecs::slotRange),
        slots -> Either.right(describeSlots(slots))
    );

    public static final Codec<Set<Integer>> SLOT_SET = Codec.either(SLOT_SPEC, SLOT_SPEC.listOf()).comapFlatMap(
        value -> value.map(DataResult::success, RestrictionCodecs::mergeSlots),
        slots -> Either.right(compactSlots(slots))
    );

    private RestrictionCodecs() {
    }

    public static <F, S> Codec<Either<F, S>> alternative(Codec<F> first, Codec<S> second) {
        return new Codec<>() {
            @Override
            public <T> DataResult<Pair<Either<F, S>, T>> decode(DynamicOps<T> ops, T input) {
                DataResult<Pair<Either<F, S>, T>> firstRead = first.decode(ops, input).map(pair -> pair.mapFirst(Either::left));
                DataResult<Pair<Either<F, S>, T>> secondRead = second.decode(ops, input).map(pair -> pair.mapFirst(Either::right));

                if (firstRead.result().isPresent() && secondRead.result().isPresent()) {
                    return DataResult.error(() -> "Ambiguous entry, it reads as both alternatives: " + input);
                }
                if (firstRead.result().isPresent()) return firstRead;
                if (secondRead.result().isPresent()) return secondRead;

                String firstError = firstRead.error().map(DataResult.PartialResult::message).orElse("unknown");
                String secondError = secondRead.error().map(DataResult.PartialResult::message).orElse("unknown");
                return DataResult.error(() -> firstError + "; or " + secondError);
            }

            @Override
            public <T> DataResult<T> encode(Either<F, S> input, DynamicOps<T> ops, T prefix) {
                return input.map(value -> first.encode(value, ops, prefix), value -> second.encode(value, ops, prefix));
            }

            @Override
            public String toString() {
                return "Alternative[" + first + ", " + second + "]";
            }
        };
    }

    public static <T> MapCodec<Optional<T>> strictOptionalField(Codec<T> codec, String name) {
        return new MapCodec<>() {
            @Override
            public <O> DataResult<Optional<T>> decode(DynamicOps<O> ops, MapLike<O> input) {
                O value = input.get(name);
                if (value == null) return DataResult.success(Optional.empty());

                return codec.parse(ops, value).map(Optional::of).mapError(error -> "Invalid '" + name + "': " + error);
            }

            @Override
            public <O> RecordBuilder<O> encode(Optional<T> value, DynamicOps<O> ops, RecordBuilder<O> prefix) {
                return value.map(present -> prefix.add(name, codec.encodeStart(ops, present))).orElse(prefix);
            }

            @Override
            public <O> Stream<O> keys(DynamicOps<O> ops) {
                return Stream.of(ops.createString(name));
            }

            @Override
            public String toString() {
                return "StrictOptionalField[" + name + "]";
            }
        };
    }

    public static DataResult<ResourceLocation> parseGroupId(String value) {
        ResourceLocation id = ResourceLocation.tryParse(qualify(value));
        return id != null ? DataResult.success(id) : DataResult.error(() -> "Not a valid group id: " + value);
    }

    public static String qualify(String value) {
        return value.indexOf(':') >= 0 ? value : Constants.MODID + ":" + value;
    }

    private static DataResult<String> validateItemOrTagId(String value) {
        String id = value.startsWith("#") ? value.substring(1) : value;
        return ResourceLocation.isValidResourceLocation(id) ? DataResult.success(value) : DataResult.error(() -> "Not a valid item or tag id: " + value);
    }

    private static DataResult<String> validateItemId(String value) {
        if (value.startsWith("#")) {
            return DataResult.error(() -> "A display must name a single item, not the tag: " + value);
        }
        return ResourceLocation.isValidResourceLocation(value) ? DataResult.success(value) : DataResult.error(() -> "Not a valid item id: " + value);
    }

    private static DataResult<String> validateSlotIndex(String value) {
        if (!value.matches("\\d{1,9}")) return DataResult.error(() -> "Slot index must be a number: " + value);

        int index = Integer.parseInt(value);
        return index >= 0 && index <= 35 ? DataResult.success(value) : DataResult.error(() -> "Index must between 0 and 35");
    }

    private static DataResult<Set<Integer>> slotIndex(int index) {
        return index >= 0 && index <= 35 ? DataResult.success(Set.of(index)) : DataResult.error(() -> "Slot index must be between 0 and 35: " + index);
    }

    private static DataResult<Set<Integer>> slotRange(String value) {
        int dash = value.indexOf('-', 1);
        if (dash < 0) {
            return value.trim().matches("\\d{1,9}") ? slotIndex(Integer.parseInt(value.trim())) : DataResult.error(() -> "Not a slot index or range: " + value);
        }

        String from = value.substring(0, dash).trim();
        String to = value.substring(dash + 1).trim();
        if (!from.matches("\\d{1,9}") || !to.matches("\\d{1,9}")) return DataResult.error(() -> "Not a slot index or range: " + value);

        int first = Integer.parseInt(from);
        int last = Integer.parseInt(to);
        if (first > 35 || last > 35) return DataResult.error(() -> "Slot index must be between 0 and 35: " + value);
        if (first > last) return DataResult.error(() -> "A slot range must count upwards: " + value);

        Set<Integer> slots = IntStream.rangeClosed(first, last).boxed().collect(Collectors.toCollection(TreeSet::new));
        return DataResult.success(slots);
    }

    private static DataResult<Set<Integer>> mergeSlots(List<Set<Integer>> specs) {
        Set<Integer> slots = new TreeSet<>();
        specs.forEach(slots::addAll);

        return slots.isEmpty() ? DataResult.error(() -> "A slot list must name at least one slot") : DataResult.success(slots);
    }

    /** Writes a slot set back out as the runs it reads best, so 0, 1, 2 and 9 become "0-2" and "9". */
    private static List<Set<Integer>> compactSlots(Set<Integer> slots) {
        List<Set<Integer>> runs = new ArrayList<>();
        TreeSet<Integer> run = new TreeSet<>();

        for (int slot : new TreeSet<>(slots)) {
            if (!run.isEmpty() && slot != run.last() + 1) {
                runs.add(run);
                run = new TreeSet<>();
            }
            run.add(slot);
        }
        if (!run.isEmpty()) runs.add(run);

        return runs;
    }

    private static String describeSlots(Set<Integer> slots) {
        TreeSet<Integer> sorted = new TreeSet<>(slots);
        return sorted.size() == 1 ? sorted.first().toString() : sorted.first() + "-" + sorted.last();
    }
}
