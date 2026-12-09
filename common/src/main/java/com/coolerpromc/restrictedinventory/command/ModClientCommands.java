package com.coolerpromc.restrictedinventory.command;

import com.coolerpromc.restrictedinventory.Constants;
import com.coolerpromc.restrictedinventory.config.CommonConfig;
import com.coolerpromc.restrictedinventory.screen.RestrictionConfigScreen;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.client.Minecraft;
import net.minecraft.server.permissions.PermissionProviderCheck;
import net.minecraft.server.permissions.PermissionSetSupplier;

public class ModClientCommands {
    private static final PermissionProviderCheck<?> CAN_CONFIG =
            new PermissionProviderCheck<>(new ConfigOrAdminCheck(() -> CommonConfig.clientCache.useClientRestriction()));

    public static <T extends PermissionSetSupplier> void register(CommandDispatcher<T> dispatcher){
        PermissionProviderCheck<T> canConfig = CAN_CONFIG.cast();
        dispatcher.register(LiteralArgumentBuilder.<T>literal(Constants.MODID).requires(canConfig)
                .then(LiteralArgumentBuilder.<T>literal("config").requires(canConfig).executes(ModClientCommands::config)));
    }

    private static <T extends PermissionSetSupplier> int config(CommandContext<T> context) {
        Minecraft.getInstance().schedule(() -> Minecraft.getInstance().gui.setScreen(new RestrictionConfigScreen()));
        return Command.SINGLE_SUCCESS;
    }
}
