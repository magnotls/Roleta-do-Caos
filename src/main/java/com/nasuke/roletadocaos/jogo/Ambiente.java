package com.nasuke.roletadocaos.jogo;

import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import com.nasuke.roletadocaos.Config;

/**
 * Enquanto uma roleta está ligada: sempre meio-dia, sem chuva, e todos enxergam no escuro.
 * Com ou sem roleta: ninguém perde os itens ao morrer.
 */
final class Ambiente {
	private Ambiente() {
	}

	/** Liga a regra do jogo que mantém itens e experiência ao morrer, seja de quê for. */
	static void manterInventario(MinecraftServer servidor) {
		if (Config.get().manter_inventario) comando(servidor, "gamerule keep_inventory true");
	}

	static void tick(MinecraftServer servidor) {
		if (servidor.getTickCount() % 20 == 0) aplicar(servidor);
	}

	static void aplicar(MinecraftServer servidor) {
		if (Config.get().sempre_dia) {
			comando(servidor, "time set noon");

			if (servidor.overworld().isRaining()) {
				comando(servidor, "weather clear");
				// O comando faz a chuva sumir aos poucos; isto para na hora, no servidor e na tela de cada um.
				servidor.overworld().setRainLevel(0);
				servidor.overworld().setThunderLevel(0);
				servidor.getPlayerList().broadcastAll(new ClientboundGameEventPacket(ClientboundGameEventPacket.STOP_RAINING, 0));
				servidor.getPlayerList().broadcastAll(new ClientboundGameEventPacket(ClientboundGameEventPacket.RAIN_LEVEL_CHANGE, 0));
				servidor.getPlayerList().broadcastAll(new ClientboundGameEventPacket(ClientboundGameEventPacket.THUNDER_LEVEL_CHANGE, 0));
			}
		}

		if (Config.get().visao_noturna) {
			for (ServerPlayer jogador : servidor.getPlayerList().getPlayers()) {
				// Sem partículas e sem ícone, para não aparecer no vídeo.
				if (jogador.isAlive() && !temNossa(jogador)) {
					jogador.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, MobEffectInstance.INFINITE_DURATION, 0, false, false, false));
				}
			}
		}
	}

	static void desfazer(ServerPlayer jogador) {
		if (temNossa(jogador)) jogador.removeEffect(MobEffects.NIGHT_VISION);
	}

	private static boolean temNossa(ServerPlayer jogador) {
		MobEffectInstance efeito = jogador.getEffect(MobEffects.NIGHT_VISION);
		return efeito != null && efeito.isInfiniteDuration() && !efeito.isVisible();
	}

	private static void comando(MinecraftServer servidor, String comando) {
		servidor.getCommands().performPrefixedCommand(servidor.createCommandSourceStack().withSuppressedOutput(), comando);
	}
}
