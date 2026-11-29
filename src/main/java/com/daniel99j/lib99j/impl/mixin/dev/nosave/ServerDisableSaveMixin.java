package com.daniel99j.lib99j.impl.mixin.dev.nosave;

import com.daniel99j.lib99j.Lib99j;
import com.daniel99j.lib99j.impl.PersonalCommands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftServer.class)
public abstract class ServerDisableSaveMixin {
    @Shadow
    public abstract PlayerList getPlayerList();

    @Shadow
    private volatile boolean isSaving;

    @Inject(method = "saveEverything", at = @At(value = "HEAD"), cancellable = true)
    private void noSave(boolean silent, boolean flush, boolean force, CallbackInfoReturnable<Boolean> cir) {
        attemptSave(cir);
        this.isSaving = false;
    }

    @Inject(method = "saveAllChunks", at = @At(value = "HEAD"), cancellable = true)
    private void noSave1(boolean silent, boolean flush, boolean force, CallbackInfoReturnable<Boolean> cir) {
        attemptSave(cir);
    }

    @Unique
    private void attemptSave(CallbackInfoReturnable<Boolean> cir) {
        if (PersonalCommands.DISABLE_SAVING_EMERGENCY) {
            for (int i = 0; i < 10; i++) {
                Lib99j.LOGGER.warn("SAVING IS DISABLED!!!");
                for (ServerPlayer player : this.getPlayerList().players) {
                    player.sendSystemMessage(Component.literal("PREVENTED SAVE!!! RUN /nosave TO ENABLE").withColor(TextColor.RED));
                    player.sendOverlayMessage(Component.literal("PREVENTED SAVE!!! RUN /nosave TO ENABLE").withColor(TextColor.RED));
                }
            }
            cir.setReturnValue(true);
        }
    }
}