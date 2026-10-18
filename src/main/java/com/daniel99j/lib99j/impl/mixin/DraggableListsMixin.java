package com.daniel99j.lib99j.impl.mixin;

import com.daniel99j.lib99j.Lib99jClient;
import com.daniel99j.lib99j.impl.OverrideListEntryPos;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.SelectableEntry;
import net.minecraft.client.gui.screens.packs.PackSelectionModel;
import net.minecraft.client.gui.screens.packs.TransferableSelectionList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TransferableSelectionList.PackEntry.class)
public abstract class DraggableListsMixin implements SelectableEntry, OverrideListEntryPos {
    @Shadow
    @Final
    private PackSelectionModel.Entry pack;
    @Shadow
    @Final
    private TransferableSelectionList this$0;
    @Shadow
    @Final
    private TransferableSelectionList parent;
    @Unique
    private boolean wasDragged = false;
    @Unique
    private double initialMouseOffset = 0;

    @Unique
    private static double oldMouseOffset;
    @Unique
    private static String previousId = null;

    @Inject(method = "extractContent", at = @At(value = "HEAD"))
    public void makeDraggable(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float a, CallbackInfo ci) {
        TransferableSelectionList.Entry entry = ((TransferableSelectionList.Entry) (Object) this);
        int relX = mouseX - entry.getContentX();
        int relY = mouseY - entry.getContentY();
        if(Minecraft.getInstance().hasShiftDown() && Lib99jClient.isLeftPressed && (this.pack.canMoveUp() || this.pack.canMoveDown())) {
            if(!Lib99jClient.alreadyDragging && relX > 0 && relY > 0 && relX < entry.getContentWidth() && relY < entry.getContentHeight()) {
                initialMouseOffset = mouseY - ((TransferableSelectionList.Entry) (Object) this).getY();
                wasDragged = true;
                Lib99jClient.alreadyDragging = true;
            }
        } else if(wasDragged) {
            wasDragged = false;
            Lib99jClient.alreadyDragging = false;
        }
        if(wasDragged) {
            graphics.requestCursor(CursorTypes.RESIZE_ALL);
            int thisIndex = this.parent.children().indexOf(this);
            int movedY = lib99j$getY();
            if(this.pack.canMoveUp() && movedY < this.parent.children().get(thisIndex-1).getContentY() - this.parent.children().get(thisIndex-1).getContentHeight() / 2) {
                this.pack.moveUp();
                oldMouseOffset = initialMouseOffset;
                previousId = this.pack.getId();
                return;
            }
            if(this.pack.canMoveDown() && movedY > this.parent.children().get(thisIndex+1).getContentY() + this.parent.children().get(thisIndex+1).getContentHeight() / 2) {
                this.pack.moveDown();
                oldMouseOffset = initialMouseOffset;
                previousId = this.pack.getId();
                return;
            }
        }
        if(this.pack.getId().equals(previousId)) {
            previousId = null;
            wasDragged = true;
            initialMouseOffset = oldMouseOffset;
        }
    }

    @Override
    public int lib99j$getY() {
        if(wasDragged) {
            return (int) (Minecraft.getInstance().mouseHandler.getScaledYPos(Minecraft.getInstance().getWindow())-initialMouseOffset);
        }
        return Integer.MAX_VALUE;
    }

    @WrapOperation(method = "extractContent", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/packs/PackSelectionModel$Entry;canMoveDown()Z"))
    public boolean hideButtons1(PackSelectionModel.Entry instance, Operation<Boolean> original) {
        return original.call(instance) && !Minecraft.getInstance().hasShiftDown();
    }

    @WrapOperation(method = "extractContent", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/packs/PackSelectionModel$Entry;canMoveUp()Z"))
    public boolean hideButtons2(PackSelectionModel.Entry instance, Operation<Boolean> original) {
        return original.call(instance) && !Minecraft.getInstance().hasShiftDown();
    }
}