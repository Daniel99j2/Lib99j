package com.daniel99j.lib99j.impl.mixin;

import com.daniel99j.lib99j.Lib99jClient;
import com.daniel99j.lib99j.impl.StructureLabelsAccessor;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.ArrayList;
import java.util.List;

@Mixin(LevelChunk.class)
public class StructureLabelsStorageMixin implements StructureLabelsAccessor {
    @Unique
    private List<Lib99jClient.StructureLabel> structureLabels = new ArrayList<>();

    @Override
    public List<Lib99jClient.StructureLabel> lib99j$getLabels() {
        return structureLabels;
    }

    @Override
    public void lib99j$setLabels(List<Lib99jClient.StructureLabel> labels) {
        structureLabels = labels;
    }
}
