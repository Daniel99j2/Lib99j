package com.daniel99j.lib99j;

import com.daniel99j.lib99j.api.*;
import com.daniel99j.lib99j.api.config.ConfigManager;
import com.daniel99j.lib99j.api.config.ModConfig;
import com.daniel99j.lib99j.api.config.SimpleModConfig;
import com.daniel99j.lib99j.api.gui.GuiUtils;
import com.daniel99j.lib99j.api.mixin.MixinTargetVerifier;
import com.daniel99j.lib99j.impl.*;
import com.daniel99j.lib99j.impl.datagen.AssetProvider;
import com.daniel99j.lib99j.impl.network.*;
import com.daniel99j.lib99j.impl.sable.CustomSableDisplay;
import com.daniel99j.lib99j.impl.sable.SableDisplayData;
import com.daniel99j.lib99j.ponder.api.PonderManager;
import com.daniel99j.lib99j.ponder.impl.PonderCommand;
import com.daniel99j.lib99j.testmod.TestingElements;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import eu.pb4.polymer.core.api.item.PolymerItemUtils;
import eu.pb4.polymer.core.api.utils.PolymerUtils;
import eu.pb4.polymer.resourcepack.api.PolymerResourcePackUtils;
import eu.pb4.polymer.virtualentity.api.VirtualEntityUtils;
import eu.pb4.polymer.virtualentity.api.data.EntityData;
import eu.pb4.polymer.virtualentity.impl.SafeBundler;
import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.ints.IntList;
import me.lucko.fabric.api.permissions.v0.Permissions;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ComponentArgument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.TextComponentTagVisitor;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.*;
import net.minecraft.network.protocol.PacketType;
import net.minecraft.network.protocol.common.CommonPacketTypes;
import net.minecraft.network.protocol.game.*;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;

/**
 * A library for all of Daniel99j's mods
 * @see GameProperties Enabling content mod settings
 * @see com.daniel99j.lib99j.api External API's
 * @see TestingElements Example usage
 */
public class Lib99j implements ModInitializer {
    public static final String MOD_ID = "lib99j";
    public static final Logger LOGGER = LoggerFactory.getLogger("Lib99j");
    @Nullable
    private static MinecraftServer server = null;
    @ApiStatus.Internal
    public static ArrayList<ServerPlayer> additionalPlayers = new ArrayList<>();

    public static boolean isDevelopingLib99j = LoadingBlastDoor.isDevelopingLib99j;
    public static boolean isDevelopmentEnvironment = LoadingBlastDoor.isDevelopmentEnvironment;
    public static boolean personalFeatures = LoadingBlastDoor.personalFeatures;

    private static boolean hasLoadedLib99j = false;

    public static SimpleModConfig<Lib99jClientConfig, Lib99jCommonConfig, Object, Object> CONFIG;

    public static Map<Long, SableDisplayData> sableDisplayData = new HashMap<>();
    public static Map<Integer, Long> sableCollisionMap = new HashMap<>();

    public static @Nullable MinecraftServer getServer() {
        return server;
    }

    public static @NotNull MinecraftServer getServerOrThrow() {
        if (server == null) throw new IllegalStateException("Server not loaded yet");
        return server;
    }

    public static void debug(String s) {
        if(isDevelopmentEnvironment) {
            Lib99j.LOGGER.info(s);
        }
    }

    public static void debug(String s, Object o) {
        if(isDevelopmentEnvironment) {
            Lib99j.LOGGER.info(s, o);
        }
    }

    @Override
    public void onInitialize() {
        ensureLoaded();
    }

    public static void ensureLoaded() {
        if(hasLoadedLib99j) return;
        hasLoadedLib99j = true;

        String[] list = FabricLoader.getInstance().getLaunchArguments(true);
        for (int i = 0; i < list.length; i++) {
            if (Objects.equals(list[i], "--gameDir") && list.length > i + 1) {
                if (list[i + 1].endsWith("\\build\\datagen")) {
                    GameProperties.markRunningDataGen();
                    break;
                }
            }
        }

        MixinTargetVerifier.verify(MOD_ID);

        PayloadTypeRegistry.serverboundPlay().register(ServerboundLib99HelloPacket.ID, ServerboundLib99HelloPacket.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ServerboundLib99jInstalledModsPacket.ID, ServerboundLib99jInstalledModsPacket.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(ClientboundLib99jHelloPacket.ID, ClientboundLib99jHelloPacket.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(ClientboundLib99jSyncConfigOptionPacket.ID, ClientboundLib99jSyncConfigOptionPacket.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(ClientboundLib99jPonderItemsPacket.ID, ClientboundLib99jPonderItemsPacket.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(ClientboundStructureLabelsPacket.ID, ClientboundStructureLabelsPacket.CODEC);

        ModInstallManager.load();
        if(FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) ServerConfigCopy.load();

        ModInstallManager.syncInstalledStatus(MOD_ID);

        ConfigManager.load();

        Class<ExampleConfig> serverConfig = FabricLoader.getInstance().isDevelopmentEnvironment() ? ExampleConfig.class : null;

        CONFIG = new SimpleModConfig<>(ConfigManager.addConfig("lib99j", new ModConfig(Lib99jClientConfig.class, serverConfig, null, Lib99jCommonConfig.class)));

        ServerParticleManager.load();
        GuiUtils.load();

        CustomEvents.GAME_LOADED.register(() -> {
            if(RegUtil.currentNamespace() != null) {
                throw new IllegalStateException("The current namespace was not cleared (currently set to {}".replace("{}", RegUtil.currentNamespace()));
            }
        });

        //only enable features on my machine so other mod developers do not forget to enable them for their mods
        if(isDevelopingLib99j) {
            GameProperties.enablePonder();
            GameProperties.enableCustomEffectBadLuck();

            RegUtil.currentModNamespace("lib99jtestelements");
            TestingElements.init();
            RegUtil.finishedWithNamespace("lib99jtestelements");

//            //this one is just for me
//            RegistryModificationUtils.addRegistryModification(Registries.BIOME.registry(), (id, tag) -> {
//                if(id.equals(Identifier.withDefaultNamespace("plains"))) {
//                    if (tag instanceof CompoundTag compound) {
//                        compound.putFloat("temperature", 0.0F);
//                    }
//                    return true;
//                }
//                return false;
//            });

            List<String> issues = new ArrayList<>();

            for (Field field : GamePacketTypes.class.getFields()) {
                try {
                    PacketType<?> type = ((PacketType<?>) field.get(null));
                    try {
                        GameCommonPacketList.getInfo(type);
                    } catch (Exception e) {
                        issues.add(type.toString());
                    }
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            for (Field field : CommonPacketTypes.class.getFields()) {
                try {
                    PacketType<?> type = ((PacketType<?>) field.get(null));
                    try {
                        GameCommonPacketList.getInfo(type);
                    } catch (Exception e) {
                        issues.add(type.toString());
                    }
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            if(!issues.isEmpty()) {
                StringBuilder out = new StringBuilder("Packet tags not set for: ");
                for (String issue : issues) {
                   out.append(", ").append(issue);
                }
                throw new IllegalStateException(out.toString());
            }
        };

        ServerLifecycleEvents.SERVER_STARTING.register((server1) -> {
            server = server1;
        });

        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            ClientLifecycleEvents.CLIENT_STARTED.register((client) -> {
                CustomEvents.GAME_LOADED.invoke();
            });
        } else if (FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER) {
            ServerLifecycleEvents.SERVER_STARTED.register((client) -> {
                CustomEvents.GAME_LOADED.invoke();
            });
        }

        PolymerResourcePackUtils.markAsRequired();
        PolymerResourcePackUtils.addModAssets(MOD_ID);
        PolymerResourcePackUtils.RESOURCE_PACK_CREATION_EVENT.register((builder -> AssetProvider.runWriters(builder::addData)));

        ServerTickEvents.START_SERVER_TICK.register((server) -> {
            if(server.tickRateManager().isFrozen()) return;
            ServerParticleManager.tick();
            VFXUtils.tick();
            PonderManager.tick();
            if(isDevelopmentEnvironment) {
                for (ServerPlayer player : Lib99j.getServer().getPlayerList().players) {
                    if(player.getPlainTextName().contains("ponder")) {
                        for (int i = 0; i < 10; i++) {
                            Lib99j.LOGGER.error("====== VERY BAD ERROR!!!! =======");
                        }
                        Lib99j.LOGGER.error("Ponder players are being added to the player list! Report to Daniel99j IMMEDIATELY!!!");
                        throw new IllegalStateException("OH SHIT I MESSED UP BAD SEE LOGS ABOVE FOR MORE INFO");
                    }
                }
            }
        });

        ServerLifecycleEvents.SERVER_STOPPING.register((server) -> {
            PonderManager.activeScenes.forEach(((player, ponderScene) -> {
                ponderScene.stopPondering(true);
            }));
            PonderManager.activeScenes.clear();
            PonderManager.scenesAboutToStart.clear();
            RunCodeClickEvent.eventMap.clear();
            ServerParticleManager.clearParticles();

            Path ponderPath = Lib99j.getServerOrThrow().storageSource.getDimensionPath(ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath("ponder", "delete"))).getParent();
            if(Files.exists(ponderPath)) try {
                Files.walkFileTree(ponderPath, new SimpleFileVisitor<>() {
                    @Override
                    public @NotNull FileVisitResult visitFile(@NonNull Path file, @NonNull BasicFileAttributes attrs) throws IOException {
                        Files.deleteIfExists(file);
                        return FileVisitResult.CONTINUE;
                    }

                    @Override
                    public @NotNull FileVisitResult postVisitDirectory(@NonNull Path dir, IOException exc) throws IOException {
                        Files.deleteIfExists(dir);
                        return FileVisitResult.CONTINUE;
                    }
                });
            } catch (Exception e) {
                Lib99j.LOGGER.error("Failed to remove save data for temporary ponder levels", e);
            }
        });

        ServerLifecycleEvents.SERVER_STOPPED.register((server) -> {
            Lib99j.server = null;
            PersonalCommands.DISABLE_SAVING_EMERGENCY = false;
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            if (!ServerParticleManager.particleTypes.isEmpty() && GameProperties.areContentModsLoaded()) ServerParticleCommand.register(dispatcher);
            if (GameProperties.areContentModsLoaded() || Lib99j.isDevelopmentEnvironment) VfxCommand.register(dispatcher);
            if (personalFeatures) PersonalCommands.register(dispatcher, environment);
            PonderCommand.register(dispatcher, registryAccess);
            Lib99jCommand.register(dispatcher);
            if(CONFIG.getCommon().extendedLocateCommand) {
                dispatcher.getRoot().addChild(Commands.literal("locate").then(Commands.literal("pieces").requires(Permissions.require("lib99j.command.locate_pieces", PermissionLevel.GAMEMASTERS)).then(Commands.argument("search", StringArgumentType.string()).executes((context) -> {
                    String search = StringArgumentType.getString(context, "search");

                    List<Component> toSend = new ArrayList<>();
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    player.getChunkTrackingView().forEach((pos) -> {
                        LevelChunk chunk = player.level().getChunkSource().getChunkNow(pos.x(), pos.z());
                        if (chunk != null) {
                            for (Map.Entry<Structure, StructureStart> both : chunk.getAllStarts().entrySet()) {
                                List<StructurePiece> pieces = both.getValue().getPieces();

                                for (StructurePiece piece : pieces) {
                                    BlockPos position = new BlockPos(piece.getBoundingBox().minX() + (piece.getBoundingBox().maxX() - piece.getBoundingBox().minX()) / 2, piece.getBoundingBox().minY() + (piece.getBoundingBox().maxY() - piece.getBoundingBox().minY()) / 2, piece.getBoundingBox().minZ() + (piece.getBoundingBox().maxZ() - piece.getBoundingBox().minZ()) / 2);
                                    String text;
                                    if (piece instanceof PoolElementStructurePiece poolElementStructurePiece) {
                                        text = poolElementStructurePiece.getElement().toString();
                                    } else {
                                        text = piece.toString();
                                    }
                                    if (text.contains(search)) {
                                        Component coordinates = ComponentUtils.wrapInSquareBrackets(Component.translatable("chat.coordinates", position.getX(), position.getY(), position.getZ()).withStyle((s) -> s.withColor(ChatFormatting.GREEN).withClickEvent(new ClickEvent.SuggestCommand("/tp @s " + position.getX() + " " + position.getY() + " " + position.getZ())).withHoverEvent(new HoverEvent.ShowText(Component.translatable("chat.coordinates.tooltip")))));
                                        Component nearby = Component.translatable("commands.locate.lib99j.piece_nearby").withStyle((s) -> s.withHoverEvent(new HoverEvent.ShowText(Component.literal(text))));
                                        toSend.add(Component.translatable("commands.locate.lib99j_piece.success", nearby, search, coordinates, player.blockPosition().distChessboard(position)));
                                    }
                                }
                            }
                        }
                    });

                    if(toSend.isEmpty()) {
                        context.getSource().sendFailure(Component.translatable("commands.locate.lib99j_piece.fail", search));
                        return 0;
                    } else {
                        for (Component text : toSend) {
                            context.getSource().sendSuccess(() -> text, false);
                        }
                        return toSend.size();
                    }
                }))).build());
            }

            LiteralArgumentBuilder<CommandSourceStack> builder = Commands.literal("lib99j-dev");

            if(Lib99j.isDevelopmentEnvironment) {
                builder.then(Commands.literal("translationcheck")
                        .executes((context) -> {
                            GuiUtils.doesPlayerHaveMods(context.getSource().getPlayer(), Map.of("vanilla", "controls.reset", "hacks", "x13.mod.xray"), (e) -> {
                                for (String s : e.matches())
                                    context.getSource().getPlayer().sendSystemMessage(Component.literal("match: " + s));
                                for (String s : e.misses())
                                    context.getSource().getPlayer().sendSystemMessage(Component.literal("miss: " + s));
                                context.getSource().getPlayer().sendSystemMessage(Component.literal("failed: " + e.checkFailed()));
                                context.getSource().getPlayer().sendSystemMessage(Component.literal("blocked: " + e.translationCheckBlocked()));
                            });
                            return 1;
                        })
                        .build());

                builder.then(Commands.literal("toast")
                        .then(Commands.argument("icon", ItemArgument.item(registryAccess))
                                .then(Commands.argument("title", ComponentArgument.textComponent(registryAccess))
                                        .executes((context) -> {
                                            GuiUtils.toast(context.getSource().getPlayer(), ItemArgument.getItem(context, "icon").createItemStack(1), ComponentArgument.getRawComponent(context, "title"), Identifier.withDefaultNamespace("test"));
                                            return 1;
                                        }))).build());

                builder.then(Commands.literal("clientexplode")
                        .executes((context) -> {
                            ArrayList<ServerPlayer> players = new ArrayList<>();
                            players.add(context.getSource().getPlayer());
                            VFXUtils.clientSideExplode(players, new ExplosionDamageCalculator(), context.getSource().getPosition().x(), context.getSource().getPosition().y(), context.getSource().getPosition().z(), 5, true, ParticleTypes.EXPLOSION_EMITTER, ParticleTypes.EXPLOSION, SoundEvents.GENERIC_EXPLODE, true);
                            return 1;
                        })
                        .build());

                builder.then(Commands.literal("garbagecollect")
                        .executes((context) -> {
                            System.gc();
                            return 1;
                        })
                        .build());

                builder.then(Commands.literal("clientitemfull")
                        .executes((context) -> {
                            var player = context.getSource().getPlayerOrException();
                            var stack = PolymerItemUtils.getPolymerItemStack(player.getMainHandItem(), player.connection.getPacketContext(), player.level().registryAccess()).copy();

                            context.getSource().sendSuccess(() -> (new TextComponentTagVisitor("")).visit(
                                    ItemStack.OPTIONAL_CODEC.encodeStart(context.getSource().registryAccess().createSerializationContext(NbtOps.INSTANCE), stack).getOrThrow()
                            ), false);
                            return 1;
                        })
                        .build());

                builder.then(Commands.literal("clearparticles")
                        .executes((context) -> {
                            VFXUtils.clearParticles(context.getSource().getPlayer());
                            return 1;
                        })
                        .build());

                builder.then(Commands.literal("firework")
                        .executes((context) -> {
                            ArrayList<ServerPlayer> players = new ArrayList<>();
                            players.add(context.getSource().getPlayer());
                            VFXUtils.fireworkExplode(players, List.of(new FireworkExplosion(FireworkExplosion.Shape.BURST, IntList.of(0x0000ff), IntList.of(0xff0000), true, true)), context.getSource().getPosition());
                            return 1;
                        })
                        .build());

                builder.then(Commands.literal("fireworkangle")
                        .executes((context) -> {
                            ArrayList<ServerPlayer> players = new ArrayList<>();
                            players.add(context.getSource().getPlayer());
                            VFXUtils.fireworkExplode(players, List.of(new FireworkExplosion(FireworkExplosion.Shape.BURST, IntList.of(0x0000ff), IntList.of(0xff0000), true, true)), context.getSource().getPosition(), new Vec3(1, -1, 0));
                            return 1;
                        })
                        .build());

                builder.then(Commands.literal("offsetshulker")
                        .executes((context) -> {
                            int mount = VirtualEntityUtils.requestEntityId();
                            int shulker = VirtualEntityUtils.requestEntityId();
                            context.getSource().getPlayerOrException().connection.send(new ClientboundAddEntityPacket(mount, UUID.randomUUID(), context.getSource().getPosition().x, context.getSource().getPosition().y, context.getSource().getPosition().z, 0, 0, EntityTypes.ARMOR_STAND, 0, Vec3.ZERO, 0));
                            context.getSource().getPlayerOrException().connection.send(new ClientboundAddEntityPacket(shulker, UUID.randomUUID(), context.getSource().getPosition().x, context.getSource().getPosition().y, context.getSource().getPosition().z, 0, 0, EntityTypes.SHULKER, 0, Vec3.ZERO, 0));
                            context.getSource().getPlayerOrException().connection.send(VirtualEntityUtils.createClientboundSetPassengersPacket(mount, IntList.of(shulker)));
                            context.getSource().getPlayerOrException().connection.send(VirtualEntityUtils.createClientboundSetPassengersPacket(shulker, IntList.of(mount)));
                            context.getSource().getPlayerOrException().connection.send(new ClientboundTeleportEntityPacket(mount, PositionMoveRotation.of(new TeleportTransition(null, context.getSource().getPosition(), Vec3.ZERO, 1, 1, false, false, Set.of(), TeleportTransition.DO_NOTHING)), Set.of(), false));
                            context.getSource().getPlayerOrException().connection.send(new ClientboundAddEntityPacket(mount, UUID.randomUUID(), context.getSource().getPosition().x, context.getSource().getPosition().y, context.getSource().getPosition().z, 0, 0, EntityTypes.ARMADILLO, 0, Vec3.ZERO, 0));
                            return 1;
                        })
                        .build());

                builder.then(Commands.literal("flyflylikeabirdbutuareabirdflyflylikearocketship")
                        .executes((context) -> {

                            EntityType<?> type = SpawnEggItem.getType(context.getSource().getPlayerOrException().getMainHandItem());
                            int entityId = VirtualEntityUtils.requestEntityId();
                            context.getSource().getPlayerOrException().connection.send(new ClientboundAddEntityPacket(entityId, UUID.randomUUID(), context.getSource().getPosition().x, context.getSource().getPosition().y, context.getSource().getPosition().z, context.getSource().getPlayer().getXRot(), context.getSource().getPlayer().getYRot(), type, 0, Vec3.ZERO, 0));
                            context.getSource().getPlayerOrException().connection.send(new ClientboundSetEntityDataPacket(entityId, List.of(SynchedEntityData.DataValue.create(EntityData.POSE, Pose.FALL_FLYING))));
                            context.getSource().getPlayerOrException().connection.send(new ClientboundSetEntityDataPacket(entityId, List.of(SynchedEntityData.DataValue.create(EntityData.FLAGS, (byte) ((1 << EntityData.GLIDING_FLAG_INDEX))))));
                            return 1;
                        })
                        .build());

                builder.then(Commands.literal("swim1")
                        .executes((context) -> {

                            EntityType<?> type = SpawnEggItem.getType(context.getSource().getPlayerOrException().getMainHandItem());
                            int entityId = VirtualEntityUtils.requestEntityId();
                            context.getSource().getPlayerOrException().connection.send(new ClientboundAddEntityPacket(entityId, UUID.randomUUID(), context.getSource().getPosition().x, context.getSource().getPosition().y, context.getSource().getPosition().z, context.getSource().getPlayer().getXRot(), context.getSource().getPlayer().getYRot(), type, 0, Vec3.ZERO, 0));
                            context.getSource().getPlayerOrException().connection.send(new ClientboundSetEntityDataPacket(entityId, List.of(SynchedEntityData.DataValue.create(EntityData.FLAGS, (byte) ((1 << EntityData.SWIMMING_FLAG_INDEX))))));
                            return 1;
                        })
                        .build());

                builder.then(Commands.literal("swim2")
                        .executes((context) -> {

                            EntityType<?> type = SpawnEggItem.getType(context.getSource().getPlayerOrException().getMainHandItem());
                            int entityId = VirtualEntityUtils.requestEntityId();
                            context.getSource().getPlayerOrException().connection.send(new ClientboundAddEntityPacket(entityId, UUID.randomUUID(), context.getSource().getPosition().x, context.getSource().getPosition().y, context.getSource().getPosition().z, context.getSource().getPlayer().getXRot(), context.getSource().getPlayer().getYRot(), type, 0, Vec3.ZERO, 0));
                            context.getSource().getPlayerOrException().connection.send(new ClientboundSetEntityDataPacket(entityId, List.of(SynchedEntityData.DataValue.create(EntityData.POSE, Pose.SWIMMING))));
                            return 1;
                        })
                        .build());

                builder.then(Commands.literal("pose")
                        .executes((context) -> {

                            EntityType<?> type = SpawnEggItem.getType(context.getSource().getPlayerOrException().getMainHandItem());
                            int entityId = VirtualEntityUtils.requestEntityId();
                            int p = Integer.parseInt(context.getSource().getPlayerOrException().getMainHandItem().getCustomName().getString());
                            Pose pose = Pose.values()[p];
                            context.getSource().getPlayerOrException().connection.send(new ClientboundAddEntityPacket(entityId, UUID.randomUUID(), context.getSource().getPosition().x, context.getSource().getPosition().y, context.getSource().getPosition().z, context.getSource().getPlayer().getXRot(), context.getSource().getPlayer().getYRot(), type, 0, Vec3.ZERO, 0));
                            context.getSource().getPlayerOrException().connection.send(new ClientboundSetEntityDataPacket(entityId, List.of(SynchedEntityData.DataValue.create(EntityData.POSE, pose))));
                            context.getSource().getPlayer().sendSystemMessage(Component.literal(pose.getSerializedName() + "(" + p + ")"));
                            return 1;
                        })
                        .build());

                builder.then(Commands.literal("lightning")
                        .executes((context) -> {
                            ArrayList<ServerPlayer> players = new ArrayList<>();
                            players.add(context.getSource().getPlayer());
                            VFXUtils.sendFakeEntity(players, context.getSource().getPosition(), EntityTypes.LIGHTNING_BOLT);
                            return 1;
                        })
                        .build());

                builder.then(Commands.literal("compacttext")
                        .executes((context) -> {
                            MutableComponent test = GuiUtils.compactText(Component.literal("testing").append("123").append(Component.literal("4")).append(Component.literal("5").withColor(0x00ff00)).append("6"));
                            context.getSource().sendSuccess(() -> test, true);
                            context.getSource().sendSuccess(() -> Component.literal(test.toString()), true);
                            return 1;
                        })
                        .build());

                builder.then(Commands.literal("tplockedcamera")
                        .executes((context) -> {
                            Vec3 pos = ((Lib99jPlayerUtilController) context.getSource().getPlayer()).lib99j$getCameraWorldPos();
                            ((Lib99jPlayerUtilController) context.getSource().getPlayer()).lib99j$unlockCamera();
                            context.getSource().getPlayer().connection.send(new BypassPacket(new ClientboundPlayerPositionPacket(-100, new PositionMoveRotation(pos, Vec3.ZERO, 0, 0), Set.of())));
                            return 1;
                        })
                        .build());

                builder.then(Commands.literal("confignow")
                        .executes((context) -> {
                            ((PlayerReconfigurator) context.getSource().getPlayerOrException().connection).lib99j$reconfigurate();
                            return 1;
                        })
                        .build());

                builder.then(Commands.literal("noconfig")
                        .executes((context) -> {
                            ((PlayerReconfigurator) context.getSource().getPlayerOrException().connection).lib99j$reconfigurate();
                            return 1;
                        })
                        .build());

                builder.then(Commands.literal("testrandomcode")
                        .executes((context) -> {
                            context.getSource().getPlayer().getInventory().add(TestingElements.TEST_UI_ITEM.create());
                            context.getSource().getPlayer().getInventory().add(TestingElements.TEST_VANILLA_GUI_ITEM.create());
                            return 1;
                        })
                        .build());

                builder.then(Commands.literal("ghostblock")
                        .executes((context) -> {
                            context.getSource().getPlayer().connection.send(new ClientboundBlockUpdatePacket(BlockPos.containing(context.getSource().getPosition()), TestingElements.TEST.defaultBlockState()));
                            return 1;
                        })
                        .build());

                builder.then(Commands.literal("shulkerblock")
                        .executes((context) -> {
                            //getCollision(context.getSource().getLevel(), context.getSource().getEntity().blockPosition(), context.getSource().getPlayer());
                            return 1;
                        })
                        .build());

                builder.then(Commands.literal("sablechunktransform")
                        .executes((context) -> {
                            SafeBundler bundler = new SafeBundler(context.getSource().getPlayer().connection::send);
                            for (SableDisplayData d : sableDisplayData.values()) {
                                //bundler.accept(new ClientboundSetEntityDataPacket(id, List.of(SynchedEntityData.DataValue.create(DisplayEntityData.TRANSLATION, context.getSource().getPosition().toVector3f().sub(80, 100, 80)))));
                                update(d.blockId(), d.offset(), context.getSource().getPlayer(), bundler, null);

                                int i = 0;
                                for (Integer id : d.collisionIds()) {
                                    update(id, d.offset().add(d.collisionOffsets()[i]), context.getSource().getPlayer(), bundler, null);
                                    i++;
                                }

                                for (CustomSableDisplay customSableDisplay : d.customSableDisplayList()) {
                                    update(customSableDisplay.getId(), d.offset(), context.getSource().getPlayer(), bundler, customSableDisplay);
                                }
                            }
                            bundler.finish();
                            return 1;
                        })
                        .build());

                builder.then(Commands.literal("closeallmenus")
                        .executes((context) -> {
                            context.getSource().getPlayer().connection.send(new ClientboundContainerClosePacket(-1));
                            return 1;
                        })
                        .build());

                builder.then(Commands.literal("transientblock")
                        .executes((context) -> {
                            BlockState state = Blocks.TNT.defaultBlockState();
                            if(context.getSource().getPlayer().getItemInHand(InteractionHand.MAIN_HAND).getItem() instanceof BlockItem bi) state = bi.getBlock().defaultBlockState();
                            context.getSource().getPlayer().connection.send(new ClientboundAddTransientBlockPacket(BlockPos.containing(context.getSource().getPosition()), state));
                            return 1;
                        })
                        .build());

                builder.then(Commands.literal("movingblock")
                        .executes((context) -> {
                            BlockPos pos = BlockPos.containing(context.getSource().getPosition()).offset(3, 0, 0).below();
                            BlockState state = Blocks.TNT.defaultBlockState();
                            if(context.getSource().getPlayer().getItemInHand(InteractionHand.MAIN_HAND).getItem() instanceof BlockItem bi) state = bi.getBlock().defaultBlockState();
                            SafeBundler bundler = new SafeBundler(context.getSource().getPlayer().connection::send);
                            bundler.accept(new ClientboundBlockUpdatePacket(pos.above(), state));
                            bundler.accept(new ClientboundBlockUpdatePacket(pos, Blocks.STICKY_PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.UP)));
                            bundler.accept(new ClientboundBlockEventPacket(pos, Blocks.STICKY_PISTON, 0, PistonBaseBlock.TRIGGER_EXTEND));
                            bundler.accept(new ClientboundBlockUpdatePacket(pos, context.getSource().getLevel().getBlockState(pos)));
                            bundler.accept(new ClientboundBlockUpdatePacket(pos.above(), context.getSource().getLevel().getBlockState(pos.above())));
                            bundler.finish();
                            return 1;
                        })
                        .build());

                builder.then(Commands.literal("reloadworld")
                        .executes((context) -> {
                            PolymerUtils.reloadLevel(context.getSource().getPlayer());
                            return 1;
                        })
                        .build());

                builder.then(Commands.literal("singlebiomechunkdata")
                        .executes((context) -> {
                            ServerPlayer player =  context.getSource().getPlayer();
                            assert player != null;
                            player.setPos(160, 0, 160);
                            player.connection.handleChatCommand(new ServerboundChatCommandPacket("fillbiome 156 -64 156 179 319 179 minecraft:desert"));
                            int size = player.level().getChunk(player.blockPosition()).getSection(0).getBiomes().getSerializedSize();
                            context.getSource().sendSystemMessage(Component.literal(String.valueOf(size)));
                            byte[] data = new byte[size];
                            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(data));
                            buf.writerIndex(0);
                            player.level().getChunk(player.blockPosition()).getSection(0).getBiomes().write(buf);
                            context.getSource().sendSystemMessage(Component.literal(Arrays.toString(data)));
                            //context.getSource().sendSystemMessage(Component.literal(String.valueOf(player.level().registryAccess().getOrThrow(Registries.BIOME).value().getId(player.level.registryAccess().getOrThrow(Registries.BIOME).value().get(Identifier.withDefaultNamespace("desert")).get().value()))));
                            var c = new ClientboundChunksBiomesPacket.ChunkBiomeData(player.level().getChunkAt(player.blockPosition()));
                            context.getSource().sendSystemMessage(Component.literal(Arrays.toString(c.buffer())));
                            var out = new byte[100];
                            Arrays.fill(out, (byte) -128);
                            FriendlyByteBuf buf2 = new FriendlyByteBuf(Unpooled.wrappedBuffer(out));
                            buf2.writerIndex(0);
                            ClientboundChunksBiomesPacket.STREAM_CODEC.encode(buf2, new ClientboundChunksBiomesPacket(List.of(c)));
                            context.getSource().sendSystemMessage(Component.literal(Arrays.toString(out)));
                            return 1;
                        })
                        .build());

                builder.then(Commands.literal("custombiome")
                        .executes((context) -> {
                            ExtraBiomeUtil.sendCustomBiomeTo(context.getSource().getPlayer(), Identifier.fromNamespaceAndPath("ponder", "area"));
                            return 1;
                        })
                        .build());

                dispatcher.getRoot().addChild(builder.build());
            }
        });

        PonderManager.load();
        LOGGER.info("Ready to rumble!");
    }

    public static void runOnMainThread(Runnable code) {
        if(FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            Minecraft.getInstance().execute(code);
        } else {
            Lib99j.getServerOrThrow().execute(code);
        }
    }

    private static void update(int id, Vec3 transform, ServerPlayer player, SafeBundler bundler, @Nullable CustomSableDisplay customSableDisplay) {
        Matrix4f matrix = new Matrix4f();

        Vector3f offset = player.getMainHandItem().is(Items.STICK) ? player.position().toVector3f() : new Vector3f(0, 100, 0);
        matrix.translate(offset);

        if(!player.getMainHandItem().is(Items.BAMBOO)) matrix.rotateXYZ((float) Math.toRadians(-player.getXRot()), (float) Math.toRadians(-player.getYRot()), 0);

        matrix.translate(new Vector3f((float) transform.x, (float) transform.y, (float) transform.z));

        Vec3 position = new Vec3(matrix.m30(), matrix.m31(), matrix.m32());
        matrix.m30(0);
        matrix.m31(0);
        matrix.m32(0);

        if(customSableDisplay != null) {
            matrix = customSableDisplay.getTransform(new Matrix4f(matrix));
            customSableDisplay.setPos(position);
        }

        //from DisplayElement#setTransformation
        float f = 1.0F / matrix.m33();
        List<SynchedEntityData.DataValue<?>> data = new ArrayList<>();

        //TODO: FIX
//        var triple = MatrixUtil.svdDecompose(new Matrix3f(matrix).scale(f));
//        data.add(SynchedEntityData.DataValue.create(DisplayEntityData.TRANSLATION, matrix.getTranslation(new Vector3f())));
//        data.add(SynchedEntityData.DataValue.create(DisplayEntityData.LEFT_ROTATION, new Quaternionf(triple.getLeft())));
//        data.add(SynchedEntityData.DataValue.create(DisplayEntityData.SCALE, new Vector3f(triple.getMiddle())));
//        data.add(SynchedEntityData.DataValue.create(DisplayEntityData.RIGHT_ROTATION, new Quaternionf(triple.getRight())));
//        bundler.accept(new ClientboundSetEntityDataPacket(id, data));
//
//        bundler.accept(new ClientboundEntityPositionSyncPacket(id, new PositionMoveRotation(position, Vec3.ZERO, 0, 0), false));
    }
}
