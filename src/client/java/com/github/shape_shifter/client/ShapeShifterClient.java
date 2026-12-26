package com.github.shape_shifter.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.lwjgl.glfw.GLFW;

public class ShapeShifterClient implements ClientModInitializer {
	private static KeyMapping morphKey;
	private static KeyMapping abilityKey;
	private static KeyMapping revertKey;
	private static KeyMapping helpKey;

	@Override
	public void onInitializeClient() {
		morphKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.shape_shifter_263.morph",
			InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_G,
			"category.shape_shifter_263"));
		abilityKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.shape_shifter_263.ability",
			InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_V,
			"category.shape_shifter_263"));
		revertKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.shape_shifter_263.revert",
			InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_X,
			"category.shape_shifter_263"));
		helpKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.shape_shifter_263.help",
			InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_H,
			"category.shape_shifter_263"));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (morphKey.consumeClick()) morph(client);
			while (abilityKey.consumeClick()) sendChat("/morph ability");
			while (revertKey.consumeClick()) sendChat("/morph revert");
			while (helpKey.consumeClick()) showHelp(client);
		});
	}

	private static void sendChat(String command) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player != null) player.connection.sendCommand(command.substring(1));
	}

	private static void morph(Minecraft client) {
		LocalPlayer player = client.player;
		if (player == null) return;

		HitResult hit = client.hitResult;
		if (hit instanceof EntityHitResult entityHit) {
			Entity entity = entityHit.getEntity();
			ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
			sendChat("/morph entity " + id);
			return;
		}
		if (hit instanceof BlockHitResult blockHit && blockHit.getType() != HitResult.Type.MISS) {
			BlockPos pos = blockHit.getBlockPos();
			ResourceLocation id = BuiltInRegistries.BLOCK.getKey(client.level.getBlockState(pos).getBlock());
			sendChat("/morph block " + id);
		} else {
			player.displayClientMessage(Component.literal("§cDonusmek icin 5 blok icindeki bir canliya veya bloka bak"), true);
		}
	}

	private static void showHelp(Minecraft client) {
		LocalPlayer player = client.player;
		if (player == null) return;
		player.displayClientMessage(Component.literal("§b[G] Dönüş §7| §a[V] Güç §7| §c[X] İptal §7| §e[H] Yardım"), false);
		player.displayClientMessage(Component.literal("Bir canlıya veya bloka bakıp G'ye bas; V ile formun gücünü kullan"), false);
	}
}
