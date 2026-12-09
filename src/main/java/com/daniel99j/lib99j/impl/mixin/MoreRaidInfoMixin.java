package com.daniel99j.lib99j.impl.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.commands.RaidCommand;
import net.minecraft.world.entity.raid.Raid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RaidCommand.class)
public class MoreRaidInfoMixin {
    @Inject(method = "check", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/raid/Raid;getGroupsSpawned()I"))
    private static void sendCenter(CommandSourceStack source, CallbackInfoReturnable<Integer> cir, @Local(name = "raid") Raid raid) {
        Component coordinates = ComponentUtils.wrapInSquareBrackets(Component.translatable("chat.coordinates", raid.getCenter().getX(), raid.getCenter().getY(), raid.getCenter().getZ()).withStyle((s) -> s.withColor(ChatFormatting.GREEN).withClickEvent(new ClickEvent.SuggestCommand("/tp @s " + raid.getCenter().getX() + " " + raid.getCenter().getY() + " " + raid.getCenter().getZ())).withHoverEvent(new HoverEvent.ShowText(Component.translatable("chat.coordinates.tooltip")))));
        source.sendSuccess(() -> Component.translatable("Center: %s", coordinates), false);
    }
}
