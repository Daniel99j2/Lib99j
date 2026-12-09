package com.daniel99j.lib99j.impl;

import com.daniel99j.lib99j.Lib99j;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.NbtPathArgument;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.UUID;

public class PersonalCommands {
    public static boolean DISABLE_SAVING_EMERGENCY = false;
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, Commands.CommandSelection environment) {
        if(FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT && environment == Commands.CommandSelection.INTEGRATED) {
            dispatcher.getRoot().addChild(Commands.literal("fuck").executes(PersonalCommands::ohShit).build());
            dispatcher.getRoot().addChild(Commands.literal("nosave").executes(PersonalCommands::ohShit).build());
        }

        dispatcher.getRoot().addChild(Commands.literal("moredata").requires(Commands.hasPermission(Commands.LEVEL_ADMINS)).then(Commands.argument("target", EntityArgument.entity()).executes(PersonalCommands::extraInfoSimple).then((Commands.argument("path", NbtPathArgument.nbtPath())).executes(PersonalCommands::extraInfoPath))).build());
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

    private static int extraInfoPath(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return extraInfo(context, true);
    }

    private static int extraInfoSimple(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return extraInfo(context, false);
    }

    private static int extraInfo(CommandContext<CommandSourceStack> context, boolean path) throws CommandSyntaxException {
        Entity e = EntityArgument.getEntity(context, "target");
        CompoundTag data = new CompoundTag();
        add(e.getClass(), e, data);
        Tag realData = data;
        if(path) {
            var list = NbtPathArgument.getPath(context, "path").get(data);
            if(list.size() == 1) {
                realData = list.getFirst();
            } else throw new IllegalArgumentException("Too few or too many tags");
        }
        Tag finalData = realData;
        context.getSource().sendSuccess(() -> Component.translatable("commands.data.entity.query", e.getDisplayName(), NbtUtils.toPrettyComponent(finalData)), false);
        return 1;
    }

    private static void add(Class<?> clazz, Entity instance, CompoundTag tag) {
        if(clazz.getSuperclass() != null) add(clazz.getSuperclass(), instance, tag);
        for (Field field : clazz.getDeclaredFields()) {
            field.setAccessible(true);
            if(!Modifier.isStatic(field.getModifiers())) {
                try {
                    Object a = field.get(instance);
                    if(a == null) continue;
                    if(a instanceof Boolean v) {
                        tag.putBoolean(field.getName(), v);
                    } else if(a instanceof Integer v) {
                        tag.putInt(field.getName(), v);
                    } else if(a instanceof Long v) {
                        tag.putLong(field.getName(), v);
                    } else if(a instanceof Short v) {
                        tag.putShort(field.getName(), v);
                    } else if(a instanceof Float v) {
                        tag.putFloat(field.getName(), v);
                    } else if(a instanceof Double v) {
                        tag.putDouble(field.getName(), v);
                    } else if(a instanceof String v) {
                        tag.putString(field.getName(), v);
                    } else if(a instanceof UUID v) {
                        tag.store(field.getName(), UUIDUtil.CODEC, v);
                    } else if(a instanceof Vec3 v) {
                        tag.store(field.getName(), Vec3.CODEC, v);
                    } else if(a instanceof ItemStack v) {
                        if(!v.isEmpty()) tag.store(field.getName(), ItemStack.CODEC, v);
                    } else if(field.getType().isEnum()) {
                        tag.putString(field.getName(), a.toString());
                    }
                } catch (Exception e) {
                    Lib99j.LOGGER.error("Failed to get extended data", e);
                }
            }
        }
    }
}
