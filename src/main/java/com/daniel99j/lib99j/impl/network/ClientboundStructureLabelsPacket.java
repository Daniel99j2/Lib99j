package com.daniel99j.lib99j.impl.network;

import com.daniel99j.lib99j.Lib99j;
import com.daniel99j.lib99j.Lib99jClient;
import com.daniel99j.lib99j.api.ModInstallManager;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Vec3i;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record ClientboundStructureLabelsPacket(ChunkPos pos, List<Lib99jClient.StructureLabel> labels) implements CustomPacketPayload {
    public static final Type<ClientboundStructureLabelsPacket> ID = new Type<>(PacketIdentifiers.CLIENTBOUND_STRUCTURE_LABEL);

    public static final StreamCodec<ByteBuf, ClientboundStructureLabelsPacket> CODEC = StreamCodec.composite(
            ChunkPos.STREAM_CODEC,
            ClientboundStructureLabelsPacket::pos,
            Lib99jClient.StructureLabel.CODEC.apply(ByteBufCodecs.list()),
            ClientboundStructureLabelsPacket::labels,
            ClientboundStructureLabelsPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }

    public static void sendTo(ChunkPos pos, ServerPlayer player) {
        if (ModInstallManager.isInstalled(Lib99j.MOD_ID, player)) {
            List<Lib99jClient.StructureLabel> list = new ArrayList<>();
            for (Map.Entry<Structure, StructureStart> both : player.level().getChunkSource().getChunkNow(pos.x(), pos.z()).getAllStarts().entrySet()) {
                List<StructurePiece> pieces = both.getValue().getPieces();

                //401 -35 32
                for (StructurePiece piece : pieces) {
                    if(list.size() > 1000) {
                        Lib99j.LOGGER.warn("Too many!");
                        continue;
                    }
                    Vec3 renderPos = Vec3.atCenterOf(new Vec3i(piece.getBoundingBox().minX() + (piece.getBoundingBox().maxX() - piece.getBoundingBox().minX()) / 2, piece.getBoundingBox().minY() + (piece.getBoundingBox().maxY() - piece.getBoundingBox().minY()) / 2, piece.getBoundingBox().minZ() + (piece.getBoundingBox().maxZ() - piece.getBoundingBox().minZ()) / 2));
                    String text = "Unknown";
                    if (piece instanceof PoolElementStructurePiece poolElementStructurePiece) {
                        text = poolElementStructurePiece.getElement().toString();
                    } else {
                        text = piece.toString();
                    }
                    list.add(new Lib99jClient.StructureLabel(text, renderPos));
                }
            }

            if(!list.isEmpty()) ServerPlayNetworking.send(player, new ClientboundStructureLabelsPacket(pos, list));
        }
    }
}