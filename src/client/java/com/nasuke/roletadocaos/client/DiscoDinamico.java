package com.nasuke.roletadocaos.client;

import java.util.List;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

import com.nasuke.roletadocaos.RoletaDoCaos;
import com.nasuke.roletadocaos.cor.Cor;
import com.nasuke.roletadocaos.jogo.Sorteio;

/**
 * Desenha, a cada giro, um disco com fatias de tamanhos diferentes no mesmo estilo da roleta padrão.
 * O topo do disco é o grau zero, e as fatias seguem no sentido horário.
 */
final class DiscoDinamico {
	static final Identifier DISCO = RoletaDoCaos.id("dinamico/disco");
	/** Escurece tudo, menos a fatia sorteada. */
	static final Identifier SOMBRA = RoletaDoCaos.id("dinamico/sombra");

	private static final int LADO = 512;
	private static final float RAIO = 212;
	private static List<Sorteio.Fatia> atuais = List.of();

	private DiscoDinamico() {
	}

	private static final class Suave extends DynamicTexture {
		Suave(String nome, NativeImage imagem) {
			super(() -> nome, imagem);
			sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
		}
	}

	static void preparar(List<Sorteio.Fatia> fatias, float parada) {
		if (fatias.equals(atuais)) return;
		atuais = fatias;
		int sorteada = fatiaEm(fatias, parada);
		float[] bordas = new float[fatias.size() + 1];
		for (int i = 0; i < fatias.size(); i++) bordas[i + 1] = bordas[i] + fatias.get(i).graus();

		NativeImage disco = new NativeImage(LADO, LADO, true);
		NativeImage sombra = new NativeImage(LADO, LADO, true);

		for (int y = 0; y < LADO; y++) {
			for (int x = 0; x < LADO; x++) {
				float dx = x + 0.5f - LADO / 2f;
				float dy = y + 0.5f - LADO / 2f;
				float raio = Mth.sqrt(dx * dx + dy * dy);
				float alfa = Mth.clamp(RAIO - raio + 0.5f, 0, 1);

				if (alfa <= 0) {
					disco.setPixel(x, y, 0);
					sombra.setPixel(x, y, 0);
					continue;
				}

				float graus = EstadoCliente.modulo((float) Math.toDegrees(Math.atan2(dx, -dy)));
				int i = 0;
				while (i < fatias.size() - 1 && graus >= bordas[i + 1]) i++;

				// Distância, em pontos, até a divisória mais próxima.
				float perto = fatias.size() < 2 ? 99 : Math.min(graus - bordas[i], bordas[i + 1] - graus) * Mth.DEG_TO_RAD * raio;
				int cor = Cor.TODAS[fatias.get(i).cor()].rgb;
				float grao = TelaDaRoleta.ruido((x / 16) * 37 + (y / 16) * 101 + 11) - 0.5f;
				int tom = Desenho.misturar(cor, grao > 0 ? 0xFFFFFF : 0, Math.abs(grao) * 0.24f);
				if (raio < 130) tom = Desenho.misturar(tom, 0, (130 - raio) / 130 * 0.35f);
				tom = Desenho.misturar(0x120F1A, tom, Mth.clamp(perto - 2, 0, 1));
				disco.setPixel(x, y, Desenho.alfa(tom, alfa));
				sombra.setPixel(x, y, i == sorteada ? 0 : Desenho.alfa(0x08050F, alfa * 0.70f));
			}
		}

		var texturas = Minecraft.getInstance().getTextureManager();
		texturas.register(DISCO, new Suave("Roleta da Morte", disco));
		texturas.register(SOMBRA, new Suave("Roleta da Morte (sombra)", sombra));
	}

	static int fatiaEm(List<Sorteio.Fatia> fatias, float graus) {
		float soma = 0;

		for (int i = 0; i < fatias.size(); i++) {
			soma += fatias.get(i).graus();
			if (graus < soma) return i;
		}

		return Math.max(0, fatias.size() - 1);
	}
}
