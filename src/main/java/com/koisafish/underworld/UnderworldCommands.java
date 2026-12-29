package com.koisafish.underworld;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.Set;

public class UnderworldCommands implements ModInitializer {
    private static final ResourceKey<Level> UNDERWORLD =
            ResourceKey.create(Registries.DIMENSION,
                    Identifier.fromNamespaceAndPath("underworld", "the_underworld"));

    private static final String[] PLACES = {
            "castle", "watchtower", "stables", "bridge_shrine",
            "ruins", "crystals", "forest"
    };

    @Override
    public void onInitialize() {
        registerVoidFallTransfer();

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
            ServerLevel nether = server.getLevel(Level.NETHER);
            ServerLevel underworld = server.getLevel(UNDERWORLD);
            if (nether == null || underworld == null) return;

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
