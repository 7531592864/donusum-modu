package com.github.shape_shifter;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ShapeShifterMod implements ModInitializer {
	public static final String MOD_ID = "shape_shifter_263";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static final Map<UUID, Morph> MORPHS = new ConcurrentHashMap<>();
	private int tickCounter;

	public enum MorphKind {
		ENTITY,
		BLOCK
	}

	public record Morph(MorphKind kind, String id) {}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
			dispatcher.register(Commands.literal("morph")
				.then(Commands.literal("entity")
					.then(Commands.argument("id", StringArgumentType.word())
						.executes(context -> morphEntity(context.getSource(), StringArgumentType.getString(context, "id")))))
				.then(Commands.literal("block")
					.then(Commands.argument("id", StringArgumentType.word())
						.executes(context -> morphBlock(context.getSource(), StringArgumentType.getString(context, "id")))))
				.then(Commands.literal("ability").executes(context -> useAbility(context.getSource())))
				.then(Commands.literal("revert").executes(context -> revert(context.getSource())))
				.then(Commands.literal("status").executes(context -> status(context.getSource())))
			)
		);

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			tickCounter++;
			if (tickCounter < 20) return;
			tickCounter = 0;
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				Morph morph = MORPHS.get(player.getUUID());
				if (morph == null) continue;

				if (morph.kind() == MorphKind.ENTITY && morph.id().endsWith("bat")) {
					player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, true, false));
				} else if (morph.kind() == MorphKind.ENTITY && morph.id().endsWith("spider")) {
					player.addEffect(new MobEffectInstance(MobEffects.JUMP, 40, 1, true, false));
				} else if (morph.kind() == MorphKind.ENTITY && morph.id().endsWith("blaze")) {
					player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 40, 0, true, false));
				}
			}
		});

		LOGGER.info("Shape Shifter 26.3 hazır!");
	}

	private static int morphEntity(CommandSourceStack source, String id) {
		if (!source.isPlayer()) return 0;
		ServerPlayer player = source.getPlayer();
		ResourceLocation location = ResourceLocation.tryParse(id);
		if (location == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(location)) {
			source.sendFailure(Component.literal("Gecersiz canli: " + id));
			return 0;
		}
		MORPHS.put(player.getUUID(), new Morph(MorphKind.ENTITY, location.toString()));
		player.displayClientMessage(Component.literal("§bCanli formu: §f" + location.getPath()), true);
		player.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.ENCHANT,
			player.getX(), player.getY() + 1.0, player.getZ(), 40, 0.6, 0.8, 0.6, 0.15);
		return 1;
	}

	private static int morphBlock(CommandSourceStack source, String id) {
		if (!source.isPlayer()) return 0;
		ServerPlayer player = source.getPlayer();
		ResourceLocation location = ResourceLocation.tryParse(id);
		if (location == null || !BuiltInRegistries.BLOCK.containsKey(location)) {
			source.sendFailure(Component.literal("Gecersiz blok: " + id));
			return 0;
		}
		MORPHS.put(player.getUUID(), new Morph(MorphKind.BLOCK, location.toString()));
		player.displayClientMessage(Component.literal("§eBlok formu: §f" + location.getPath()), true);
		player.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT,
			player.getX(), player.getY() + 1.0, player.getZ(), 40, 0.6, 0.8, 0.6, 0.15);
		return 1;
	}

	private static int revert(CommandSourceStack source) {
		if (!source.isPlayer()) return 0;
		ServerPlayer player = source.getPlayer();
		MORPHS.remove(player.getUUID());
		player.removeAllEffects();
		player.displayClientMessage(Component.literal("§aInsan formuna donuldu"), true);
		return 1;
	}

	private static int status(CommandSourceStack source) {
		if (!source.isPlayer()) return 0;
		ServerPlayer player = source.getPlayer();
		Morph morph = MORPHS.get(player.getUUID());
		if (morph == null) {
			player.displayClientMessage(Component.literal("§7Form: Insan"), true);
		} else {
			String type = morph.kind() == MorphKind.ENTITY ? "Canli" : "Blok";
			player.displayClientMessage(Component.literal("§a" + type + ": §f" + morph.id()), true);
		}
		return 1;
	}

	private static int useAbility(CommandSourceStack source) {
		if (!source.isPlayer()) return 0;
		ServerPlayer player = source.getPlayer();
		Morph morph = MORPHS.get(player.getUUID());
		if (morph == null) {
			player.displayClientMessage(Component.literal("§cOnce G tusuyla bir seye donus"), true);
			return 0;
		}

		if (morph.kind() == MorphKind.BLOCK) {
			Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(morph.id()));
			if (block == null) return 0;
			BlockPos pos = player.blockPosition().relative(player.getDirection().getOpposite());
			if (player.level().isEmptyBlock(pos) || player.level().getBlockState(pos).canBeReplaced()) {
				player.level().setBlock(pos, block.defaultBlockState(), 3);
				player.displayClientMessage(Component.literal("§e" + block.getName().getString() + " yerlestirildi"), true);
			} else {
				player.displayClientMessage(Component.literal("§cBuraya blok yerlestirilemez"), true);
			}
			return 1;
		}

		String id = morph.id();
		if (id.endsWith("zombie")) {
			player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 1));
			player.displayClientMessage(Component.literal("§2Zombi Gucu aktif"), true);
		} else if (id.endsWith("spider") || id.endsWith("cave_spider")) {
			player.addEffect(new MobEffectInstance(MobEffects.JUMP, 300, 2));
			player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 1));
			player.displayClientMessage(Component.literal("§8Orumcek Ziplama ve Hiz"), true);
		} else if (id.endsWith("creeper")) {
			player.level().explode(player, player.getX(), player.getY(), player.getZ(), 2.5F, false, Level.ExplosionInteraction.MOB);
			player.displayClientMessage(Component.literal("§aCreeper patlamasi"), true);
		} else if (id.endsWith("enderman")) {
			double x = player.getX() + (player.getRandom().nextDouble() - 0.5) * 24;
			double z = player.getZ() + (player.getRandom().nextDouble() - 0.5) * 24;
			double y = player.getY();
			player.randomTeleport(x, y, z, true);
			player.displayClientMessage(Component.literal("§5Enderman Isinlamasi"), true);
		} else if (id.endsWith("blaze")) {
			player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 0));
			player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 0));
			player.displayClientMessage(Component.literal("§6Alev Saplamasi"), true);
		} else if (id.endsWith("witch")) {
			player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 300, 1));
			player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 300, 1));
			player.displayClientMessage(Component.literal("§dCadinin Iksiri"), true);
		} else if (id.endsWith("cow") || id.endsWith("pig")) {
			player.heal(6.0F);
			player.displayClientMessage(Component.literal("§aIyilestirme"), true);
		} else {
			player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 1));
			player.addEffect(new MobEffectInstance(MobEffects.JUMP, 300, 1));
			player.displayClientMessage(Component.literal("§bCanli Kabiliyeti: Hiz ve Ziplama"), true);
		}
		return 1;
	}
}
