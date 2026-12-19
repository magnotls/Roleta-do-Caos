package com.nasuke.roletadocaos.client;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

import com.nasuke.roletadocaos.RoletaDoCaos;
import com.nasuke.roletadocaos.rede.EstadoPayload;

public class RoletaDoCaosClient implements ClientModInitializer {
	private static final KeyMapping.Category CATEGORIA = KeyMapping.Category.register(RoletaDoCaos.id("geral"));
	private static final KeyMapping ABRIR_MENU = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.roletadocaos.menu", InputConstants.Type.KEYBOARD, InputConstants.KEY_R, CATEGORIA));

	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(EstadoPayload.TYPE, (estado, contexto) -> EstadoCliente.receber(estado));
		ClientPlayConnectionEvents.DISCONNECT.register((conexao, cliente) -> cliente.execute(EstadoCliente::limpar));
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, RoletaDoCaos.id("roleta"), TelaDaRoleta::desenhar);

		ClientTickEvents.END_CLIENT_TICK.register(cliente -> {
			if (!cliente.isPaused()) EstadoCliente.tick();

			while (ABRIR_MENU.consumeClick()) {
				if (cliente.player != null && cliente.gui.screen() == null) cliente.gui.setScreen(new MenuScreen());
			}
		});
	}
}
