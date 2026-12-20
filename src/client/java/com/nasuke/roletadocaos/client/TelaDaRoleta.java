package com.nasuke.roletadocaos.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

import com.nasuke.roletadocaos.Config;
import com.nasuke.roletadocaos.cor.Cor;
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
				if (e.situacao() == Situacao.JOGANDO) desafio(g, e, cor, t);
			}
			case ONDA -> {
				if (e.situacao() == Situacao.PERDEU) errou(g, t);
				else if (e.situacao() == Situacao.VENCEU) naoSaia(g, t);
				else if (e.situacao() == Situacao.QUASE) quase(g);
			}
			case ABERTO -> {
				if (e.situacao() == Situacao.VENCEU) vitoria(g, "CONSEGUIU!", "YOU MADE IT!", t, e.rodada());

				if (e.situacao() == Situacao.QUASE) {
					quase(g);
					fuja(g, e, t);
				}
			}
			case INTERVALO -> {
				if (e.situacao() == Situacao.QUASE) vitoria(g, "ESCAPOU!", "YOU ESCAPED!", t, e.rodada());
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

	/** Largura que sobrevive ao corte 9:16 dos Shorts. Nada importante pode passar dela. */
	private static float faixa(GuiGraphicsExtractor g) {
		return Math.min(g.guiWidth(), g.guiHeight() * 9f / 16f);
	}

	/** Aumenta os textos quando a tela é grande para a escala da interface, como na vertical. */
	private static float ui(GuiGraphicsExtractor g) {
		return Mth.clamp((int) (faixa(g) / 130f * 2) / 2f, 1, 4);
	}

	private static float lado(GuiGraphicsExtractor g) {
		return faixa(g) * 0.80f * (float) Config.get().tamanho_roleta;
	}

	private static float centroDaRoleta(GuiGraphicsExtractor g) {
		return g.guiHeight() * 0.43f;
	}

	private static void roleta(GuiGraphicsExtractor g, float angulo, float escala, boolean revelada, float t) {
		if (escala <= 0.01f) return;
		float lado = lado(g);
		float pulso = 0.5f + 0.5f * Mth.sin(t * 0.55f);
		int fatia = fatiaNoTopo(angulo);
		int brilho = revelada ? Cor.TODAS[fatia].rgb : 0xFFC84A;

		g.pose().pushMatrix();
		g.pose().translate(g.guiWidth() / 2f, centroDaRoleta(g));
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
		float topo = Math.max(4, centroDaRoleta(g) - lado(g) / 2 - 27 * u);
		Desenho.contornado(g, pt, x, topo, 1.5f * u, Desenho.alfa(0xFFCC33, a), faixa(g) * 0.92f);
		Desenho.contornado(g, en, x, topo + 14 * u, u, Desenho.alfa(0xFFFFFF, a), faixa(g) * 0.92f);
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
		g.pose().pushMatrix();
		g.pose().translate(g.guiWidth() / 2f, centroDaRoleta(g) + lado(g) / 2 + 17 * u);
		g.pose().scale(u * Math.max(0.01f, Desenho.pop(t / 8f)));
		nome(g, cor, -11, 2.4f);
		g.pose().popMatrix();
	}

	private static void nome(GuiGraphicsExtractor g, Cor cor, float y, float escala) {
		float max = faixa(g) / ui(g) * 0.92f;
		Desenho.contornado(g, cor.pt, 0, y, escala, claro(cor), max);
		Desenho.contornado(g, cor.en, 0, y + 9 * escala + 1, escala * 0.5f, 0xFFFFFFFF, max);
	}

	/** O bloco é o cronômetro: a cor escorre de cima para baixo e o número fica dentro. */
	private static void desafio(GuiGraphicsExtractor g, EstadoPayload e, Cor cor, float t) {
		float restam = Math.max(0, e.total() - t);
		int segundos = Mth.ceil(restam / 20f);
		boolean urgente = segundos <= 5;
		float batida = 1 - (restam / 20f - (segundos - 1)); // 0 no começo de cada segundo
		if (urgente) bordaVermelha(g, 0.15f + 0.35f * (1 - batida));

		float u = ui(g);
		float tremor = urgente ? (1 - batida) * 1.6f : 0;
		g.pose().pushMatrix();
		g.pose().translate(g.guiWidth() / 2f, u * (9 - 90 * (1 - Desenho.pop((t - 3) / 9f))));
		g.pose().scale(u);

		g.pose().pushMatrix();
		g.pose().translate(Mth.sin(t * 5.1f) * tremor, 20 + Mth.cos(t * 6.3f) * tremor);
		g.pose().scale(urgente ? 1.18f - 0.18f * Desenho.suave(batida * 3) : 1);
		bloco(g, cor, restam / Math.max(1, e.total()));
		Desenho.contornado(g, Integer.toString(segundos), 1, -9, 2.4f, 0xFFFFFFFF, 36);
		g.pose().popMatrix();

		nome(g, cor, 46, 1.7f);
		g.pose().popMatrix();
	}

	/** Bloco de 40x40 em volta da origem, com grão de 5 em 5 pontos. */
	private static void bloco(GuiGraphicsExtractor g, Cor cor, float cheio) {
		g.fill(-21, -21, 21, 21, 0xFF0E0B14);
		int nivel = 20 - Math.round(40 * cheio);

		for (int x = 0; x < 8; x++) {
			for (int y = 0; y < 8; y++) {
				float grao = ruido(x * 31 + y * 7 + 5) - 0.5f;
				int tom = Desenho.misturar(cor.rgb, grao > 0 ? 0xFFFFFF : 0x000000, Math.abs(grao) * 0.28f);
				int vazio = Desenho.misturar(tom, 0x14101C, 0.78f);
				int x1 = x * 5 - 20;
				int y1 = y * 5 - 20;
				int corte = Mth.clamp(nivel, y1, y1 + 5);
				if (corte > y1) g.fill(x1, y1, x1 + 5, corte, vazio);
				if (corte < y1 + 5) g.fill(x1, corte, x1 + 5, y1 + 5, tom);
			}
		}

		if (cheio > 0 && cheio < 1) g.fill(-20, nivel, 20, nivel + 1, 0xB0FFFFFF);
	}

	private static void bordaVermelha(GuiGraphicsExtractor g, float a) {
		int cor = Desenho.alfa(0xFF1010, a);
		int altura = g.guiHeight() / 5;
		g.fillGradient(0, 0, g.guiWidth(), altura, cor, 0x00FF1010);
		g.fillGradient(0, g.guiHeight() - altura, g.guiWidth(), g.guiHeight(), 0x00FF1010, cor);
	}

	private static void errou(GuiGraphicsExtractor g, float t) {
		float a = Math.min(1, (34 - t) / 8f);
		if (a <= 0) return;
		bordaVermelha(g, 0.6f * a);
		float tremor = Math.max(0, 1 - t / 16f) * 4;
		cartaz(g, "ERROU!", "WRONG!", 0xFF4040, a, 3 - 2 * Desenho.suave(t / 5f), Mth.sin(t * 4.1f) * tremor, Mth.cos(t * 5.3f) * tremor);
	}

	private static void naoSaia(GuiGraphicsExtractor g, float t) {
		float a = Math.min(1, (50 - t) / 10f);
		if (a > 0) cartaz(g, "NÃO SE MEXA!", "DON'T MOVE!", 0xFFD84A, a, Math.max(0.01f, Desenho.pop(t / 8f)), 0, 0);
	}

	private static void quase(GuiGraphicsExtractor g) {
		float t = EstadoCliente.desdeSituacao;
		float a = Math.min(1, (45 - t) / 10f);
		if (a > 0) cartaz(g, "QUASE!", "ALMOST!", 0xFF9A2E, a, Math.max(0.01f, Desenho.pop((t + 1) / 8f)), 0, 0);
	}

	/** Contagem até o mundo voltar, para quem ainda está lá embaixo. */
	private static void fuja(GuiGraphicsExtractor g, EstadoPayload e, float t) {
		float restam = Math.max(0, e.total() - t);
		int segundos = Mth.ceil(restam / 20f);
		float batida = 1 - (restam / 20f - (segundos - 1));
		boolean urgente = segundos <= 5;
		if (urgente) bordaVermelha(g, 0.15f + 0.35f * (1 - batida));
		float u = ui(g);
		float max = faixa(g) / u * 0.92f;
		g.pose().pushMatrix();
		g.pose().translate(g.guiWidth() / 2f, u * 22);
		g.pose().scale(u);
		g.pose().pushMatrix();
		g.pose().scale(urgente ? 1.25f - 0.25f * Desenho.suave(batida * 3) : 1);
		Desenho.contornado(g, Integer.toString(segundos), 0, -13, 3, urgente ? 0xFFFF5050 : 0xFFFFFFFF, max);
		g.pose().popMatrix();
		Desenho.contornado(g, "FUJA!", 0, 15, 1.3f, 0xFFFF9A2E, max);
		Desenho.contornado(g, "GET OUT!", 0, 27, 0.8f, 0xFFFFFFFF, max);
		g.pose().popMatrix();
	}

	/** Carimbo por cima da tela de morte, abaixo dos botões. */
	static void carimboDeMorte(GuiGraphicsExtractor g) {
		if (EstadoCliente.atual == null || EstadoCliente.atual.situacao() != Situacao.ESMAGADO) return;
		float t = EstadoCliente.desdeSituacao;
		float u = ui(g);
		float max = faixa(g) / u * 0.92f;
		g.pose().pushMatrix();
		g.pose().translate(g.guiWidth() / 2f, g.guiHeight() * 0.86f);
		g.pose().rotate(-0.06f);
		g.pose().scale(u * (3 - 2 * Desenho.suave(t / 6f)));
		Desenho.contornado(g, "ESMAGADO!", 0, -14, 2.6f, 0xFFFF4040, max);
		Desenho.contornado(g, "CRUSHED!", 0, 11, 1.2f, 0xFFFFFFFF, max);
		g.pose().popMatrix();
	}

	private static void vitoria(GuiGraphicsExtractor g, String pt, String en, float t, int semente) {
		if (t > 60) return;
		float a = Math.min(1, (60 - t) / 12f);
		confete(g, t, a, semente);
		cartaz(g, pt, en, 0x5BE04A, a, Math.max(0.01f, Desenho.pop((t + 1) / 9f)), 0, 0);
	}

	private static void cartaz(GuiGraphicsExtractor g, String pt, String en, int rgb, float a, float escala, float dx, float dy) {
		float u = ui(g);
		float max = faixa(g) / u * 0.92f;
		g.pose().pushMatrix();
		g.pose().translate(g.guiWidth() / 2f + dx, g.guiHeight() * 0.27f + dy);
		g.pose().scale(u * escala);
		Desenho.contornado(g, pt, 0, -14, 2.6f, Desenho.alfa(rgb, a), max);
		Desenho.contornado(g, en, 0, 11, 1.3f, Desenho.alfa(0xFFFFFF, a), max);
		g.pose().popMatrix();
	}

	private static void confete(GuiGraphicsExtractor g, float t, float a, int semente) {
		float escala = g.guiHeight() / 240f;

		for (int i = 0; i < 70; i++) {
			float s1 = ruido(i * 3 + semente * 211);
			float s2 = ruido(i * 3 + 1 + semente * 211);
			float s3 = ruido(i * 3 + 2 + semente * 211);
			float x = g.guiWidth() / 2f + (s1 - 0.5f) * 6f * escala * t * (1 - t / 170f);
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
