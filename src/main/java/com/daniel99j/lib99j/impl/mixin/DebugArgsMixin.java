package com.daniel99j.lib99j.impl.mixin;

import com.daniel99j.lib99j.Lib99jClient;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugScreenEntryList;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DebugScreenEntryList.class)
public abstract class DebugArgsMixin {
    @Shadow
    public abstract boolean isCurrentlyEnabled(Identifier location);

    @Inject(method = "rebuildCurrentList", at = @At(value = "TAIL"))
    private void setDebugArgValues(CallbackInfo ci) {
        for (Identifier arg : Lib99jClient.DEBUG_ARGS) {
            try {
                SharedConstantsAccessor.class.getMethod(arg.getPath().toUpperCase(), boolean.class).invoke(null, this.isCurrentlyEnabled(arg));
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }

        //noinspection ConstantValue
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT && Minecraft.getInstance() != null && Minecraft.getInstance().levelExtractor != null && Minecraft.getInstance().levelExtractor.debugRenderer != null) Minecraft.getInstance().levelExtractor.debugRenderer.refreshRendererList();
    }
}