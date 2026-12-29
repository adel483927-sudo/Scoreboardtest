package com.koisafish.underworld;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

public class UnderworldCommands implements ModInitializer {
    private static final ResourceKey<Level> UNDERWORLD =
            ResourceKey.create(Registries.DIMENSION,
                    Identifier.fromNamespaceAndPath("underworld", "the_underworld"));

    private static final String RETURN_MODE_TAG_PREFIX = "koisafish_underworld:return_mode:";

    private static final String[] MEMORIAL_PLAYERS = {
            "Jaden_MAN", "Wifies", "Rejoicin", "Kuzerane",
            "LuigiToan", "PestoPasta2009", "DeanTheBean9",
            "iMajesticRose", "Nufuli", "Spepticle", "Deputy_Ace",
            "Leowook", "Raxby"
    };

    private static final String[] PLACES = {
            "castle", "watchtower", "stables", "bridge_shrine",
            "ruins", "crystals", "forest"
    };

    @Override
    public void onInitialize() {
        registerVoidFallTransfer();
        ServerLifecycleEvents.SERVER_STARTED.register(UnderworldCommands::spawnForestMemorials);

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("underworld")
                        .then(Commands.literal("tp")
                                .then(Commands.argument("place", StringArgumentType.word())
                                        .suggests((context, builder) -> {
                                            for (String name : PLACES) builder.suggest(name);
                                            return builder.buildFuture();
                                        })
                                        .executes(context -> teleportToPlace(
                                                context.getSource(),
                                                StringArgumentType.getString(context, "place")
                                        ))
                                )
                        )
                        .then(Commands.literal("help").executes(context -> {
                            context.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal(
                                    "Use /underworld tp <castle|watchtower|stables|bridge_shrine|ruins|crystals|forest>"
                            ), false);
                            return 1;
                        }))
                )
        );
    }

    /*
     * Falling below the Nether's build limit transfers the player to the
     * same X/Z in the Underworld, above its terrain, so the player continues
     * falling after the dimension transfer. A true zero-loading-screen
     * transition is not possible for a separate vanilla dimension.
     */
    private static void registerVoidFallTransfer() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            enforceUnderworldAdventureRules(server);

            ServerLevel nether = server.getLevel(Level.NETHER);
            if (nether == null) return;
            ServerLevel underworld = server.getLevel(UNDERWORLD);
            if (underworld == null) return;

            for (ServerPlayer player : nether.players()) {
                if (player.getY() >= nether.getMinY() - 1) continue;

                int x = player.blockPosition().getX();
                int z = player.blockPosition().getZ();
                int groundY = underworld.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z
                );

                // A long drop makes the landing lethal unless the player has a Totem of Undying.
                double dropY = Math.min(groundY + 128.0, underworld.getMaxY() - 2.0);
                player.teleportTo(
                        underworld,
                        x + 0.5,
                        dropY,
                        z + 0.5,
                        Set.of(),
                        player.getYRot(),
                        player.getXRot(),
                        true
                );
                player.fallDistance = 0.0F;
                player.setDeltaMovement(0.0, -0.25, 0.0);
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "The void opens beneath you..."
                ));
            }
        });
    }

    /*
     * The actual Underworld prevents ordinary block placement and breaking.
     * Adventure mode enforces that server-side without a client mod. Preserve
     * each player's original game mode in a persistent scoreboard tag so it
     * can be restored when they leave the dimension.
     */
    private static void enforceUnderworldAdventureRules(net.minecraft.server.MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            boolean inside = player.level().dimension().equals(UNDERWORLD);

            if (inside) {
                boolean hasReturnMode = player.getScoreboardTags().stream()
                        .anyMatch(tag -> tag.startsWith(RETURN_MODE_TAG_PREFIX));
                if (!hasReturnMode) {
                    player.addScoreboardTag(RETURN_MODE_TAG_PREFIX + player.gameMode().name());
                }

                if (player.gameMode() != GameType.ADVENTURE) {
                    player.setGameMode(GameType.ADVENTURE);
                }
            } else {
                for (String tag : player.getScoreboardTags()) {
                    if (!tag.startsWith(RETURN_MODE_TAG_PREFIX)) continue;

                    String savedMode = tag.substring(RETURN_MODE_TAG_PREFIX.length());
                    player.removeScoreboardTag(tag);
                    try {
                        GameType previousMode = GameType.valueOf(savedMode);
                        if (player.gameMode() != previousMode) {
                            player.setGameMode(previousMode);
                        }
                    } catch (IllegalArgumentException ignored) {
                        System.err.println("[Koisafish Underworld] Could not restore game mode '" + savedMode
                                + "' for " + player.getName().getString());
                    }
                    break;
                }
            }
        }
    }

    private static void spawnForestMemorials(net.minecraft.server.MinecraftServer server) {
        ServerLevel underworld = server.getLevel(UNDERWORLD);
        if (underworld == null) return;

        // Carpet supplies the /player command and its fake-player implementation.
        if (server.getCommands().getDispatcher().getRoot().getChild("player") == null) {
            System.err.println("[Koisafish Underworld] Carpet's /player command is unavailable; memorials were not spawned.");
            return;
        }

        TagKey<Structure> forestTag = TagKey.create(
                Registries.STRUCTURE,
                Identifier.fromNamespaceAndPath("underworld", "the_forest")
        );
        BlockPos origin = BlockPos.ZERO;
        BlockPos forest = underworld.findNearestMapStructure(forestTag, origin, 256, false);
        if (forest == null) {
            System.err.println("[Koisafish Underworld] No generated underworld:the_forest structure found within 256 chunks of the Underworld spawn.");
            return;
        }

        int[][] offsets = {
                {-3, -3}, {0, -3}, {3, -3}, {-3, 0}, {0, 0},
                {3, 0}, {-3, 3}, {0, 3}, {3, 3}, {-6, 0},
                {6, 0}, {0, 6}, {0, -6}
        };

        for (int i = 0; i < MEMORIAL_PLAYERS.length; i++) {
            String name = MEMORIAL_PLAYERS[i];
            if (server.getPlayerList().getPlayerByName(name) != null) continue;

            int x = forest.getX() + offsets[i][0];
            int z = forest.getZ() + offsets[i][1];
            int y = underworld.getHeight(
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z
            );
            Vec3 spawnPosition = new Vec3(x + 0.5, y, z + 0.5);
            CommandSourceStack source = server.createCommandSourceStack()
                    .withLevel(underworld)
                    .withPosition(spawnPosition)
                    .withPermission(LevelBasedPermissionSet.OWNER);

            // Carpet fake players are created by its own command, in survival, at the forest.
            server.getCommands().performPrefixedCommand(
                    source, "player " + name + " spawn in survival"
            );
        }
    }

    private static int teleportToPlace(CommandSourceStack source, String place)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel targetWorld = source.getServer().getLevel(UNDERWORLD);
        if (targetWorld == null) {
            source.sendFailure(net.minecraft.network.chat.Component.literal(
                    "Underworld dimension is not loaded. Check the Underworld datapack."
            ));
            return 0;
        }

        String tagId = switch (place.toLowerCase()) {
            case "castle" -> "castle";
            case "watchtower" -> "watchtower";
            case "stables" -> "stables";
            case "bridge_shrine", "shrine" -> "bridge_shrine";
            case "ruins" -> "underworld_ruins";
            case "crystals" -> "underworld_crystals";
            case "forest" -> "the_forest";
            default -> null;
        };

        if (tagId == null) {
            source.sendFailure(net.minecraft.network.chat.Component.literal(
                    "Unknown destination. Use /underworld help."
            ));
            return 0;
        }

        TagKey<Structure> structureTag = TagKey.create(
                Registries.STRUCTURE,
                Identifier.fromNamespaceAndPath("underworld", tagId)
        );

        BlockPos searchOrigin = player.blockPosition();
        BlockPos found = targetWorld.findNearestMapStructure(
                structureTag, searchOrigin, 256, false
        );

        if (found == null) {
            source.sendFailure(net.minecraft.network.chat.Component.literal(
                    "No generated " + place + " found within 256 chunks."
            ));
            return 0;
        }

        int safeY = targetWorld.getHeight(
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                found.getX(), found.getZ()
        ) + 1;

        player.teleportTo(
                targetWorld,
                found.getX() + 0.5,
                safeY,
                found.getZ() + 0.5,
                Set.of(),
                player.getYRot(),
                player.getXRot(),
                true
        );

        source.sendSuccess(() -> net.minecraft.network.chat.Component.literal(
                "Teleported to nearest " + place + " at "
                        + found.getX() + ", " + safeY + ", " + found.getZ()
        ), false);
        return 1;
    }
}
