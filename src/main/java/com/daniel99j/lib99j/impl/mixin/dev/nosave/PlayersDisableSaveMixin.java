package com.daniel99j.lib99j.impl.mixin.dev.nosave;

import com.daniel99j.lib99j.Lib99j;
import com.daniel99j.lib99j.impl.PersonalCommands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(PlayerList.class)
public abstract class PlayersDisableSaveMixin {
    @Shadow
    @Final
    public List<ServerPlayer> players;

    @Inject(method = "saveAll", at = @At(value = "HEAD"), cancellable = true)
    private void noSave(CallbackInfo ci) {
        attemptSave(ci);
    }

    @Inject(method = "save", at = @At(value = "HEAD"), cancellable = true)
    private void noSave1(ServerPlayer player, CallbackInfo ci) {
        attemptSave(ci);
    }

    @Unique
    private void attemptSave(CallbackInfo cir) {
        if (PersonalCommands.DISABLE_SAVING_EMERGENCY) {
            for (int i = 0; i < 10; i++) {
                Lib99j.LOGGER.warn("SAVING IS DISABLED!!!");
                for (ServerPlayer player : this.players) {
                    player.sendSystemMessage(Component.literal("PREVENTED SAVE!!! RUN /nosave TO ENABLE").withColor(TextColor.RED));
                    player.sendOverlayMessage(Component.literal("PREVENTED SAVE!!! RUN /nosave TO ENABLE").withColor(TextColor.RED));
                }
            }
            cir.cancel();
        }
    }
}