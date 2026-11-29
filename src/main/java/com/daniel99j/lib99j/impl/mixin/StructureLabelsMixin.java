package com.daniel99j.lib99j.impl.mixin;

import com.daniel99j.lib99j.Lib99jClient;
import com.daniel99j.lib99j.impl.StructureLabelsAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.debug.StructureRenderer;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.util.debug.DebugSubscriptions;
import net.minecraft.util.debug.DebugValueAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(StructureRenderer.class)
public class StructureLabelsMixin {
    @Inject(method = "emitGizmos", at = @At(value = "HEAD"))
    private void addLabels(double camX, double camY, double camZ, DebugValueAccess debugValues, Frustum frustum, float partialTicks, CallbackInfo ci) {
        if (Minecraft.getInstance().debugEntries.isCurrentlyEnabled(Lib99jClient.STRUCTURE_LABELS)) {
            debugValues.forEachChunk(DebugSubscriptions.STRUCTURES, (chunkPos, info) -> {
                if(!info.isEmpty()) {
                    for (Lib99jClient.StructureLabel label : ((StructureLabelsAccessor) Minecraft.getInstance().player.level().getChunkSource().getChunkNow(chunkPos.x(), chunkPos.z())).lib99j$getLabels()) {
                        Gizmos.billboardText(label.name(), label.pos(), TextGizmo.Style.whiteAndCentered().withScale(0.16F));
                    }
                }
            });
        }
    }
}
