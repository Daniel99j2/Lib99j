package com.daniel99j.lib99j.impl.mixin;

import com.daniel99j.lib99j.impl.OverrideListEntryPos;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.SelectableEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractSelectionList.Entry.class)
public abstract class DraggableListsRenderingMixin implements SelectableEntry {
    @Inject(method = "getY", at = @At(value = "HEAD"), cancellable = true)
    public void overrideY(CallbackInfoReturnable<Integer> cir) {
        if(this instanceof OverrideListEntryPos overrideListEntryPos) {
            int i = overrideListEntryPos.lib99j$getY();
            if(i != Integer.MAX_VALUE) {
                cir.setReturnValue(i);
            }
        }
    }
}