package com.coolerpromc.restrictedinventory.command;

import com.mojang.serialization.MapCodec;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionSet;

import java.util.function.BooleanSupplier;

public record ConfigOrAdminCheck(BooleanSupplier allowEveryone) implements PermissionCheck {
    private static final MapCodec<ConfigOrAdminCheck> MAP_CODEC = MapCodec.unit(() -> new ConfigOrAdminCheck(() -> false));

    @Override
    public boolean check(PermissionSet source) {
        return this.allowEveryone.getAsBoolean() || CommandPermissionLevels.LEVEL_ADMINS.check(source);
    }

    @Override
    public MapCodec<? extends PermissionCheck> codec() {
        return MAP_CODEC;
    }
}
