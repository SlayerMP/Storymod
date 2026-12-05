package com.example.storymod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.command.CommandManager;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class StoryMod implements ModInitializer {

    public static final String NPC_NAME = "Commander Reyes";

    // The dialogue script. Edit these lines to change what the NPC says.
    private static final List<String> DIALOGUE = List.of(
            "Commander Reyes: Stay low, recruit. The sky is not safe tonight.",
            "Commander Reyes: Something fell near the ridge. We need eyes on it.",
            "Commander Reyes: Take this rifle. You'll need it where we're going."
    );

    // Tracks which line each player is on.
    private final Map<UUID, Integer> progress = new HashMap<>();

    @Override
    public void onInitialize() {

        // Right-click the NPC to advance the dialogue.
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (entity instanceof VillagerEntity villager
                    && villager.hasCustomName()
                    && villager.getCustomName().getString().equals(NPC_NAME)) {

                if (!world.isClient) {
                    int index = progress.getOrDefault(player.getUuid(), 0);
                    player.sendMessage(Text.literal(DIALOGUE.get(Math.min(index, DIALOGUE.size() - 1))), false);
                    progress.put(player.getUuid(), index + 1);
                }
                return ActionResult.SUCCESS;
            }
            return ActionResult.PASS;
        });

        // Commands: /npc spawns the story character, /meteor triggers the strike.
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(CommandManager.literal("npc").executes(ctx -> {
                World world = ctx.getSource().getWorld();
                var pos = ctx.getSource().getPosition();

                VillagerEntity npc = new VillagerEntity(EntityType.VILLAGER, world);
                npc.setPosition(pos.x, pos.y, pos.z);
                npc.setCustomName(Text.literal(NPC_NAME));
                npc.setCustomNameVisible(true);
                npc.setAiDisabled(true); // stands still like a staged character
                world.spawnEntity(npc);

                ctx.getSource().sendFeedback(() -> Text.literal("Spawned " + NPC_NAME), false);
                return 1;
            }));

            dispatcher.register(CommandManager.literal("meteor").executes(ctx -> {
                World world = ctx.getSource().getWorld();
                var pos = ctx.getSource().getPosition();

                // Explosion at the target point. Check this call's signature
                // against your Minecraft version if it doesn't compile.
                world.createExplosion(null, pos.x, pos.y, pos.z, 6.0f, World.ExplosionSourceType.TNT);

                ctx.getSource().sendFeedback(() -> Text.literal("Meteor strike!"), true);
                return 1;
            }));
        });
    }
}
