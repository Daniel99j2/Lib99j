package com.daniel99j.lib99j.impl.mixin;

import com.daniel99j.lib99j.Lib99jClient;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class MouseClickMixin {
    @Inject(method = "onButton", at = @At(value = "HEAD"))
    public void detectClick(long handle, MouseButtonInfo rawButtonInfo, int action, CallbackInfo ci) {
        if(rawButtonInfo.button() == 1) {
            boolean pressed = action == 1;
            Lib99jClient.isLeftPressed = pressed;
            if(!pressed) Lib99jClient.alreadyDragging = false;
        }
    }
}