package com.daniel99j.lib99j.impl.mixin.dev.nosave;

import com.daniel99j.lib99j.impl.PersonalCommands;
import net.minecraft.server.level.ServerChunkCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerChunkCache.class)
public abstract class ChunkCacheDisableSaveMixin {
    @Inject(method = "save", at = @At(value = "HEAD"), cancellable = true)
    private void noSave1(boolean flushStorage, CallbackInfo ci) {
        if (PersonalCommands.DISABLE_SAVING_EMERGENCY) {
            ci.cancel();
        }
    }
}