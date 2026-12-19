package com.nasuke.roletadocaos.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

import com.nasuke.roletadocaos.Config;
import com.nasuke.roletadocaos.cor.Cor;
import com.nasuke.roletadocaos.jogo.Fase;
import com.nasuke.roletadocaos.jogo.Situacao;
import com.nasuke.roletadocaos.rede.EstadoPayload;

/** Roleta, revelação, cronômetro e resultado. Tudo fica no eixo central, para servir em vídeo vertical. */
final class TelaDaRoleta {
	private static final Identifier DISCO = Desenho.textura("disco");
	private static final Identifier FATIA = Desenho.textura("fatia_acesa");
	private static final Identifier SOMBRA = Desenho.textura("sombra");
	private static final Identifier[] ARO = {Desenho.textura("aro_0"), Desenho.textura("aro_1")};
	private static final Identifier CENTRO = Desenho.textura("centro");
	private static final Identifier PONTEIRO = Desenho.textura("ponteiro");
	private static final Identifier BRILHO = Desenho.textura("brilho");

	/** Posição do giro ao longo do tempo: arranca rápido e desacelera devagar até parar. */
	private static final float[] CURVA = new float[257];

	static {
		float soma = 0;

		for (int i = 1; i < CURVA.length; i++) {
			float t = (i - 0.5f) / 256f;
			soma += Math.min(t / 0.07f, 1) * (float) Math.pow(1 - t, 2.1);
			CURVA[i] = soma;
		}

		for (int i = 0; i < CURVA.length; i++) CURVA[i] /= soma;
	}

	private static int ultimaFatia;
	private static long ultimoTique;
	private static long batida;

	private TelaDaRoleta() {
	}

	static void novoGiro() {
		ultimaFatia = fatiaNoTopo(EstadoCliente.anguloInicial);
		batida = 0;
	}

	private static float angulo(float t) {
		float p = Mth.clamp(t, 0, 1) * 256;
		int i = Math.min(255, (int) p);
		return Mth.lerp(Mth.lerp(p - i, CURVA[i], CURVA[i + 1]), EstadoCliente.anguloInicial, EstadoCliente.anguloFinal);
	}

	private static int fatiaNoTopo(float angulo) {
		return Math.round(EstadoCliente.modulo(-angulo) / 30f) % 12;
	}

	static void desenhar(GuiGraphicsExtractor g, DeltaTracker relogio) {
		EstadoPayload e = EstadoCliente.atual;
		if (e == null) return;

		float parcial = relogio.getGameTimeDeltaPartialTick(true);
		float t = EstadoCliente.passados + parcial;
		Cor cor = Cor.TODAS[Mth.clamp(e.resultado(), 0, 11)];

		switch (e.fase()) {
			case GIRO -> {
				float angulo = angulo(t / e.total());
				tiques(angulo);
				roleta(g, angulo, Desenho.pop(t / 9f), false, t);
				titulo(g, "ROLETA DAS CORES", "COLOR WHEEL", Math.min(1, t / 8f));
			}
			case REVELACAO -> {
				roleta(g, EstadoCliente.anguloFinal, 1, true, t);
				nomeRevelado(g, cor, t);
			}
			case DESAFIO -> {
				if (t < 7) roleta(g, EstadoCliente.anguloFinal, 1 - Desenho.suave(t / 7f), true, 20);
				if (e.situacao() == Situacao.VENCEU) vitoria(g, e.rodada());
				else desafio(g, e, cor, t);
			}
			case CASTIGO -> {
				if (e.situacao() == Situacao.JOGANDO) tempoEsgotado(g, t);
				else if (e.situacao() == Situacao.VENCEU) vitoria(g, e.rodada());
			}
			case RESULTADO -> {
				if (e.situacao() == Situacao.VENCEU) vitoria(g, e.rodada());
			}
			default -> { }
		}
	}

	/** Som e batida do ponteiro exatamente quando uma divisória passa por ele. */
	private static void tiques(float angulo) {
		int fatia = fatiaNoTopo(angulo);
		if (fatia == ultimaFatia) return;
		ultimaFatia = fatia;
		long agora = Util.getMillis();
		batida = agora;

		if (agora - ultimoTique >= 45) {
			float lento = Math.min(1, (agora - ultimoTique) / 400f);
			ultimoTique = agora;
			Sons.TIQUE.tocar(1.15f - lento * 0.25f, 0.6f + lento * 0.4f);
		}
	}

	/** Aumenta painéis e textos quando a tela é grande para a escala da interface, como na vertical. */
	private static float ui(GuiGraphicsExtractor g) {
		return Mth.clamp((int) (Math.min(g.guiWidth() / 200f, g.guiHeight() / 240f) * 2) / 2f, 1, 4);
	}

	private static float lado(GuiGraphicsExtractor g) {
		return Math.min(g.guiWidth() * 0.94f, g.guiHeight() * 0.70f) * (float) Config.get().tamanho_roleta;
	}

	private static void roleta(GuiGraphicsExtractor g, float angulo, float escala, boolean revelada, float t) {
		if (escala <= 0.01f) return;
		float lado = lado(g);
		float pulso = 0.5f + 0.5f * Mth.sin(t * 0.55f);
		int fatia = fatiaNoTopo(angulo);
		int brilho = revelada ? Cor.TODAS[fatia].rgb : 0xFFC84A;

		g.pose().pushMatrix();
		g.pose().translate(g.guiWidth() / 2f, g.guiHeight() * 0.50f);
		g.pose().scale(escala);

		g.pose().pushMatrix();
		g.pose().scale(lado * 1.55f / 256f);
		g.blit(RenderPipelines.GUI_TEXTURED, BRILHO, -128, -128, 0, 0, 256, 256, 256, 256, 256, 256,
				Desenho.alfa(brilho, revelada ? 0.55f + 0.35f * pulso : 0.35f));
		g.pose().popMatrix();

		Desenho.quadro(g, DISCO, lado, angulo, 0xFFFFFFFF);
		float anguloDaFatia = angulo + fatia * 30f;

		if (revelada) {
			Desenho.quadro(g, SOMBRA, lado, anguloDaFatia, Desenho.alfa(0xFFFFFF, Math.min(1, t / 5f)));
			Desenho.quadro(g, FATIA, lado, anguloDaFatia, Desenho.alfa(0xFFFFFF, Math.max(0.22f * pulso, 1 - t / 6f)));
		} else {
			Desenho.quadro(g, FATIA, lado, anguloDaFatia, Desenho.alfa(0xFFFFFF, 0.42f));
		}

		int quadro = (int) (revelada ? t / 3 : t / 5) & 1;
		Desenho.quadro(g, ARO[quadro], lado, 0, 0xFFFFFFFF);
		Desenho.quadro(g, CENTRO, lado, 0, 0xFFFFFFFF);

		// O ponteiro é empurrado pela divisória e volta.
		float desde = Util.getMillis() - batida;
		float balanco = revelada ? 0 : 13f * Math.max(0, 1 - desde / 130f);
		g.pose().translate(0, -lado * 0.46f);
		g.pose().rotate((float) Math.toRadians(balanco));
		g.pose().translate(0, lado * 0.46f);
		Desenho.quadro(g, PONTEIRO, lado, 0, 0xFFFFFFFF);
		g.pose().popMatrix();
	}

	private static void titulo(GuiGraphicsExtractor g, String pt, String en, float a) {
		float x = g.guiWidth() / 2f;
		float u = ui(g);
		float topo = Math.max(4, g.guiHeight() * 0.50f - lado(g) / 2 - 27 * u);
		Desenho.texto(g, pt, x, topo, 1.6f * u, Desenho.alfa(0xFFCC33, a), g.guiWidth() - 12);
		Desenho.texto(g, en, x, topo + 15 * u, u, Desenho.alfa(0xD8D0E6, a), g.guiWidth() - 12);
	}

	private static int claro(Cor cor) {
		return cor == Cor.PRETO ? 0xFFB9B9C4 : Desenho.misturar(cor.rgb, 0xFFFFFF, switch (cor) {
			case AZUL, ROXO, MARROM -> 0.40f;
			case CINZA -> 0.25f;
			default -> 0.10f;
		});
	}

	private static void nomeRevelado(GuiGraphicsExtractor g, Cor cor, float t) {
		float u = ui(g);
		int l = Math.min((int) (g.guiWidth() / u) - 12, 190);
		g.pose().pushMatrix();
		g.pose().translate(g.guiWidth() / 2f, g.guiHeight() * 0.50f + lado(g) * 0.22f);
		g.pose().scale(u * Math.max(0.01f, Desenho.pop(t / 8f)));
		Desenho.painel(g, -l / 2, -25, l, 50, claro(cor));
		Desenho.texto(g, cor.pt, 0, -18, 3, claro(cor), l - 14);
		Desenho.texto(g, cor.en, 0, 9, 1.3f, 0xFFFFFFFF, l - 14);
		g.pose().popMatrix();
	}

	private static void desafio(GuiGraphicsExtractor g, EstadoPayload e, Cor cor, float t) {
		if (e.situacao() != Situacao.JOGANDO) return;
		float restam = Math.max(0, e.total() - t);
		int segundos = Mth.ceil(restam / 20f);
		boolean urgente = segundos <= 5;
		float batimento = urgente ? 1 - (restam / 20f - (segundos - 1)) : 1; // 0 no início de cada segundo
		float u = ui(g);
		int l = Math.min((int) (g.guiWidth() / u) - 8, 176);
		int corTempo = urgente ? 0xFFFF4040 : segundos <= 10 ? Desenho.OURO : 0xFFFFFFFF;

		if (urgente) bordaVermelha(g, 0.15f + 0.35f * (1 - batimento));

		g.pose().pushMatrix();
		g.pose().translate(g.guiWidth() / 2f, u * (5 - 70 * (1 - Desenho.pop((t - 3) / 9f))));
		g.pose().scale(u);
		Desenho.painel(g, -l / 2, 0, l, 56, urgente ? 0xFFFF4040 : claro(cor));

		// Amostra da cor
		g.fill(-l / 2 + 7, 8, -l / 2 + 39, 40, 0xFF000000);
		g.fill(-l / 2 + 8, 9, -l / 2 + 38, 39, 0xFF000000 | cor.rgb);
		g.fill(-l / 2 + 8, 9, -l / 2 + 38, 12, 0x40FFFFFF);
		g.fill(-l / 2 + 8, 36, -l / 2 + 38, 39, 0x40000000);

		Desenho.texto(g, "PISE NO / STEP ON", 0, 7, 0.8f, 0xFFB7AECB, l - 92);
		Desenho.texto(g, cor.pt, 0, 16, 1.7f, claro(cor), l - 92);
		Desenho.texto(g, cor.en, 0, 32, 1, 0xFFFFFFFF, l - 92);

		g.pose().pushMatrix();
		g.pose().translate(l / 2f - 23, 24);
		g.pose().scale(urgente ? 1.35f - 0.35f * Desenho.suave(batimento * 3) : 1);
		Desenho.texto(g, Integer.toString(segundos), 0, -10, 2.6f, corTempo, 36);
		g.pose().popMatrix();

		// Barra de tempo
		int cheia = l - 14;
		g.fill(-l / 2 + 7, 45, l / 2 - 7, 50, 0xFF000000);
		g.fill(-l / 2 + 7, 45, -l / 2 + 7 + Math.round(cheia * restam / Math.max(1, e.total())), 50, corTempo);
		g.pose().popMatrix();
	}

	private static void bordaVermelha(GuiGraphicsExtractor g, float a) {
		int cor = Desenho.alfa(0xFF1010, a);
		int altura = g.guiHeight() / 5;
		g.fillGradient(0, 0, g.guiWidth(), altura, cor, 0x00FF1010);
		g.fillGradient(0, g.guiHeight() - altura, g.guiWidth(), g.guiHeight(), 0x00FF1010, cor);
	}

	private static void tempoEsgotado(GuiGraphicsExtractor g, float t) {
		bordaVermelha(g, 0.65f);
		float tremor = Math.max(0, 1 - t / 16f) * 4;
		g.pose().pushMatrix();
		g.pose().translate(g.guiWidth() / 2f + Mth.sin(t * 4.1f) * tremor, g.guiHeight() * 0.36f + Mth.cos(t * 5.3f) * tremor);
		float u = ui(g);
		g.pose().scale(u * (3 - 2 * Desenho.suave(t / 5f)));
		float max = g.guiWidth() / u - 16;
		Desenho.texto(g, "TEMPO ESGOTADO!", 0, -16, 3, 0xFFFF4040, max);
		Desenho.texto(g, "TIME'S UP!", 0, 14, 1.6f, 0xFFFFFFFF, max);
		g.pose().popMatrix();
	}

	private static void vitoria(GuiGraphicsExtractor g, int semente) {
		float t = EstadoCliente.desdeSituacao;
		if (t > 70) return;
		float a = Math.min(1, (70 - t) / 12f);
		confete(g, t, a, semente);
		g.pose().pushMatrix();
		g.pose().translate(g.guiWidth() / 2f, g.guiHeight() * 0.30f);
		float u = ui(g);
		g.pose().scale(u * Math.max(0.01f, Desenho.pop((t + 1) / 9f)));
		float max = g.guiWidth() / u - 16;
		Desenho.texto(g, "CONSEGUIU!", 0, -16, 3.4f, Desenho.alfa(0x5BE04A, a), max);
		Desenho.texto(g, "YOU MADE IT!", 0, 16, 1.6f, Desenho.alfa(0xFFFFFF, a), max);
		g.pose().popMatrix();
	}

	private static void confete(GuiGraphicsExtractor g, float t, float a, int semente) {
		float escala = g.guiHeight() / 240f;

		for (int i = 0; i < 70; i++) {
			float s1 = ruido(i * 3 + semente * 211);
			float s2 = ruido(i * 3 + 1 + semente * 211);
			float s3 = ruido(i * 3 + 2 + semente * 211);
			float x = g.guiWidth() / 2f + (s1 - 0.5f) * 9f * escala * t * (1 - t / 170f);
			float y = g.guiHeight() * 0.32f + (-(2 + 4.5f * s2) * t + 0.11f * t * t) * escala;
			g.pose().pushMatrix();
			g.pose().translate(x, y);
			g.pose().rotate(t * (s3 - 0.5f) * 0.6f);
			g.pose().scale(escala);
			g.fill(-2, -1, 2, 2, Desenho.alfa(Cor.TODAS[i % 10].rgb, a));
			g.pose().popMatrix();
		}
	}

	private static float ruido(int n) {
		n = n * 0x9E3779B1;
		n ^= n >>> 15;
		n *= 0x85EBCA77;
		n ^= n >>> 13;
		return (n & 0xFFFF) / 65535f;
	}
}
