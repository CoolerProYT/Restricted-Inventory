package com.coolerpromc.restrictedinventory.command;

import com.coolerpromc.restrictedinventory.Constants;
import com.coolerpromc.restrictedinventory.config.CommonConfig;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.permissions.PermissionProviderCheck;

public class ModCommands {
    private static final PermissionProviderCheck<CommandSourceStack> CAN_CONFIG =
            new PermissionProviderCheck<>(new ConfigOrAdminCheck(CommonConfig::useClientRestriction));

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher){
        dispatcher.register(Commands.literal(Constants.MODID).requires(CAN_CONFIG)
                .then(Commands.literal("config").requires(CAN_CONFIG).executes(_ -> 1)));
    }
}
