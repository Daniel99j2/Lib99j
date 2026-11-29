package com.daniel99j.lib99j.impl;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public class PersonalCommands {
    public static boolean DISABLE_SAVING_EMERGENCY = false;
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, Commands.CommandSelection environment) {
        if(FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT && environment == Commands.CommandSelection.INTEGRATED) {
            dispatcher.getRoot().addChild(Commands.literal("fuck").executes(PersonalCommands::ohShit).build());
            dispatcher.getRoot().addChild(Commands.literal("nosave").executes(PersonalCommands::ohShit).build());
        }
    }

    private static int ohShit(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        if(!context.getSource().getServer().isSingleplayerOwner(context.getSource().getPlayerOrException().nameAndId())) {
            context.getSource().sendSuccess(() -> Component.literal("Ya cant do that!!!"), true);
            return 0;
        }
        DISABLE_SAVING_EMERGENCY = !DISABLE_SAVING_EMERGENCY;

        context.getSource().sendSuccess(() -> Component.literal("Set disable saving to "+DISABLE_SAVING_EMERGENCY), true);

        return 1;
    }
}
