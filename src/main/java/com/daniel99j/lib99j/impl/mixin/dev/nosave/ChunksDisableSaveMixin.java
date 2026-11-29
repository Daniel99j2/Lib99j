package com.daniel99j.lib99j.impl.mixin.dev.nosave;

import com.daniel99j.lib99j.impl.PersonalCommands;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkMap.class)
public abstract class ChunksDisableSaveMixin {
    @Inject(method = "save", at = @At(value = "HEAD"), cancellable = true)
    private void noSave1(ChunkAccess chunk, CallbackInfoReturnable<Boolean> cir) {
        if (PersonalCommands.DISABLE_SAVING_EMERGENCY) {
            cir.setReturnValue(false);
        }
    }
}