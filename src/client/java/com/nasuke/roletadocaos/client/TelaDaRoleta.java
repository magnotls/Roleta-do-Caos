package com.nasuke.roletadocaos.client;

import java.util.Locale;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import com.nasuke.roletadocaos.Config;
import com.nasuke.roletadocaos.cor.Cor;
import com.nasuke.roletadocaos.jogo.Fase;
import com.nasuke.roletadocaos.jogo.Nivel;
import com.nasuke.roletadocaos.jogo.Situacao;
import com.nasuke.roletadocaos.jogo.Sorteavel;
import com.nasuke.roletadocaos.jogo.Sorteio;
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
		EstadoPayload e = EstadoCliente.atual;
		float graus = EstadoCliente.modulo(-angulo);
		return e == null || e.fatias().isEmpty() ? Math.round(graus / 30f) % 12 : DiscoDinamico.fatiaEm(e.fatias(), graus);
	}

	static void desenhar(GuiGraphicsExtractor g, DeltaTracker relogio) {
		EstadoPayload e = EstadoCliente.atual;
		if (e == null) return;

		float parcial = relogio.getGameTimeDeltaPartialTick(true);
		float t = EstadoCliente.passados + parcial;
		Cor cor = Cor.TODAS[Mth.clamp(e.resultado(), 0, 11)];

		if (Tema.de(e, "crafting") && e.situacao() == Situacao.VENCEU && e.fase() != Fase.GIRO && e.fase() != Fase.REVELACAO) {
			if (!(Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen)) vitoriaDoCrafting(g, e);
			return;
		}

		if (Tema.de(e, "troll") && (e.fase() == Fase.GIRO || e.fase() == Fase.REVELACAO || e.fase() == Fase.DESAFIO)) {
			troll(g, e, cor, t);
			return;
		}

		switch (e.fase()) {
			case GIRO -> {
				float angulo = angulo(t / e.total());
				tiques(angulo);
				roleta(g, angulo, Desenho.pop(t / 9f), false, t);
				float a = Math.min(1, t / 8f);
				if (EstadoCliente.morte()) titulo(g, "ROLETA DA MORTE", "DEATH WHEEL", 0xFF4A4A, a);
				else if (Tema.de(e, "blocos")) titulo(g, "ROLETA DOS BLOCOS", "BLOCK WHEEL", 0x6FD3F7, a);
				else if (Tema.de(e, "crafting")) titulo(g, "ROLETA DE CRAFTING", "CRAFTING WHEEL", 0xF2A65A, a);
				else titulo(g, "ROLETA DAS CORES", "COLOR WHEEL", 0xFFCC33, a);
			}
			case REVELACAO -> {
				roleta(g, EstadoCliente.anguloFinal, 1, true, t);
				if (Tema.deItens(e)) itemRevelado(g, e, t);
				else nomeRevelado(g, cor, t);
			}
			case DESAFIO -> {
				if (t < 7) roleta(g, EstadoCliente.anguloFinal, 1 - Desenho.suave(t / 7f), true, 20);
				if (e.situacao() == Situacao.JOGANDO) {
					if (Tema.deItens(e)) procura(g, e, t);
					else desafio(g, e, cor, t);
				}
			}
			case PREPARO -> {
				if (t < 7) roleta(g, EstadoCliente.anguloFinal, 1 - Desenho.suave(t / 7f), true, 20);
				if (e.situacao() == Situacao.JOGANDO) preparo(g, e, cor, t);
			}
			case PROIBIDO -> {
				if (e.situacao() == Situacao.JOGANDO) proibido(g, e, cor, t);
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
				if (EstadoCliente.morte() && e.situacao() == Situacao.VENCEU) vitoria(g, "SALVO!", "YOU ARE SAFE!", t, e.rodada());
				if (e.situacao() == Situacao.QUASE) vitoria(g, "ESCAPOU!", "YOU ESCAPED!", t, e.rodada());
			}
			default -> { }
		}
	}

	// ------------------------------------------------------------ Troll Color

	/** O texto que aparece no lugar do nome da cor: a palavra escolhida no comando, ou o próprio nome. */
	private static String textoTroll(EstadoPayload e, Cor cor) {
		return e.palavra().isEmpty() ? cor.pt : e.palavra();
	}

	/** Sem disco: as palavras trocam no meio da tela e param na sorteada, como no vídeo de referência. */
	private static void troll(GuiGraphicsExtractor g, EstadoPayload e, Cor cor, float t) {
		float meio = g.guiHeight() * 0.34f;

		switch (e.fase()) {
			case GIRO -> {
				float progresso = t / e.total();
				float angulo = angulo(progresso);
				tiques(angulo);
				Cor agora = Cor.TODAS[Mth.clamp(fatiaNoTopo(angulo), 0, 11)];
				// A palavra escolhida toma o lugar do nome da cor o giro inteiro: o marrom passa sempre como "COCÔ".
				String texto = agora == cor ? textoTroll(e, cor) : agora.pt;
				float pulo = 1 + 0.12f * Math.max(0, 1 - (Util.getMillis() - batida) / 120f);
				palavra(g, texto, agora, meio, pulo);
				legenda(g, "GIRANDO...", 0xFFFFFFFF, meio, 1);
			}
			case REVELACAO -> {
				palavra(g, textoTroll(e, cor), cor, meio, Math.max(0.01f, Desenho.pop(t / 8f)));
				legenda(g, "SOME EM " + Mth.ceil(Config.get().troll_desafio_segundos) + "s", Desenho.OURO, meio, Math.min(1, t / 6f));
			}
			case DESAFIO -> {
				// A palavra some logo: o tempo corre com a tela limpa, para não atrapalhar o vídeo.
				if (e.situacao() != Situacao.JOGANDO || t >= 12) return;
				float a = 1 - t / 12f;
				palavra(g, textoTroll(e, cor), cor, meio, 1 - 0.3f * (1 - a), a);
			}
			default -> {
			}
		}
	}

	private static void palavra(GuiGraphicsExtractor g, String texto, Cor cor, float y, float escala) {
		palavra(g, texto, cor, y, escala, 1);
	}

	private static void palavra(GuiGraphicsExtractor g, String texto, Cor cor, float y, float escala, float a) {
		float u = ui(g);
		g.pose().pushMatrix();
		g.pose().translate(g.guiWidth() / 2f, y);
		g.pose().scale(u * escala);
		// A cor da palavra é a cor escolhida, quase pura (só o preto clareia, senão some no contorno).
		int rgb = cor == Cor.PRETO ? 0xFF4A4A55 : Desenho.misturar(cor.rgb, 0xFFFFFF, 0.08f);
		Desenho.contornado(g, texto, 0, -14, 3.2f, Desenho.alfa(rgb, a), faixa(g) / u * 0.94f);
		g.pose().popMatrix();
	}

	private static void legenda(GuiGraphicsExtractor g, String texto, int rgb, float y, float a) {
		float u = ui(g);
		g.pose().pushMatrix();
		g.pose().translate(g.guiWidth() / 2f, y + 20 * u);
		g.pose().scale(u);
		Desenho.contornado(g, texto, 0, 0, 1.3f, Desenho.alfa(rgb, a), faixa(g) / u * 0.9f);
		g.pose().popMatrix();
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
		boolean dinamico = EstadoCliente.atual != null && !EstadoCliente.atual.fatias().isEmpty();
		int corDaFatia = dinamico ? EstadoCliente.atual.fatias().get(fatia).cor() : fatia;
		int brilho = revelada ? Tema.rgb(EstadoCliente.atual, corDaFatia, 0) : EstadoCliente.morte() ? 0xFF3030 : 0xFFC84A;

		g.pose().pushMatrix();
		g.pose().translate(g.guiWidth() / 2f, centroDaRoleta(g));
		g.pose().scale(escala);

		g.pose().pushMatrix();
		g.pose().scale(lado * 1.55f / 256f);
		g.blit(RenderPipelines.GUI_TEXTURED, BRILHO, -128, -128, 0, 0, 256, 256, 256, 256, 256, 256,
				Desenho.alfa(brilho, revelada ? 0.55f + 0.35f * pulso : 0.35f));
		g.pose().popMatrix();

		if (dinamico) {
			Desenho.quadro(g, DiscoDinamico.DISCO, lado, angulo, 0xFFFFFFFF);
			if (Tema.deItens(EstadoCliente.atual)) icones(g, EstadoCliente.atual, lado, angulo);
			if (revelada) Desenho.quadro(g, DiscoDinamico.SOMBRA, lado, angulo, Desenho.alfa(0xFFFFFF, Math.min(1, t / 5f) * (0.85f + 0.15f * pulso)));
		} else {
			Desenho.quadro(g, DISCO, lado, angulo, 0xFFFFFFFF);
			float anguloDaFatia = angulo + fatia * 30f;

			if (revelada) {
				Desenho.quadro(g, SOMBRA, lado, anguloDaFatia, Desenho.alfa(0xFFFFFF, Math.min(1, t / 5f)));
				Desenho.quadro(g, FATIA, lado, anguloDaFatia, Desenho.alfa(0xFFFFFF, Math.max(0.22f * pulso, 1 - t / 6f)));
			} else {
				Desenho.quadro(g, FATIA, lado, anguloDaFatia, Desenho.alfa(0xFFFFFF, 0.42f));
			}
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

	/** Um bloco no meio de cada fatia, girando junto com o disco. */
	private static void icones(GuiGraphicsExtractor g, EstadoPayload e, float lado, float angulo) {
		float graus = 0;

		for (Sorteio.Fatia fatia : e.fatias()) {
			g.pose().pushMatrix();
			g.pose().rotate((float) Math.toRadians(angulo + graus + fatia.graus() / 2));
			g.pose().translate(0, -lado * 0.295f);
			g.pose().scale(lado * 0.135f / 16f);
			g.fakeItem(new ItemStack(Tema.item(e, fatia.cor()).icone()), -8, -8);
			g.pose().popMatrix();
			graus += fatia.graus();
		}
	}

	private static String minutos(int segundos) {
		return segundos < 60 ? Integer.toString(segundos) : segundos / 60 + ":" + String.format(Locale.ROOT, "%02d", segundos % 60);
	}

	/** O bloco salta do meio da roleta, com o nome, a dificuldade e o tempo. */
	private static void itemRevelado(GuiGraphicsExtractor g, EstadoPayload e, float t) {
		Sorteavel bloco = Tema.item(e, e.resultado());
		float u = ui(g);
		float pop = Math.max(0.01f, Desenho.pop(t / 9f));
		float lado = lado(g);

		g.pose().pushMatrix();
		g.pose().translate(g.guiWidth() / 2f, centroDaRoleta(g) + Mth.sin(t * 0.18f) * 1.5f * u);
		g.pose().scale(pop);
		g.pose().pushMatrix();
		g.pose().scale(lado * 0.95f / 256f);
		g.blit(RenderPipelines.GUI_TEXTURED, BRILHO, -128, -128, 0, 0, 256, 256, 256, 256, 256, 256, Desenho.alfa(0xFFF3C4, 0.95f));
		g.pose().popMatrix();
		g.pose().scale(lado * 0.46f / 16f);
		g.fakeItem(new ItemStack(bloco.icone()), -8, -8);
		g.pose().popMatrix();

		float max = faixa(g) / u * 0.94f;
		g.pose().pushMatrix();
		g.pose().translate(g.guiWidth() / 2f, centroDaRoleta(g) + lado / 2 + 17 * u);
		g.pose().scale(u * pop);
		Desenho.contornado(g, bloco.pt(), 0, -13, 2, 0xFFFFFFFF, max);
		Desenho.contornado(g, bloco.en(), 0, 4, 0.9f, 0xFFD8D0E6, max);
		int segundos = Math.round(segundosDe(e, bloco.nivel()));
		String tempo = segundos >= 60 && segundos % 60 == 0 ? segundos / 60 + " MIN" : segundos + " S";
		Desenho.contornado(g, bloco.nivel().pt + " / " + bloco.nivel().en + "  " + tempo, 0, 13, 0.85f,
				0xFF000000 | Desenho.misturar(bloco.nivel().rgb, 0xFFFFFF, 0.3f), max);
		g.pose().popMatrix();
	}

	private static float segundosDe(EstadoPayload e, Nivel nivel) {
		return (float) (Tema.de(e, "crafting") ? Config.get().segundosDoCrafting(nivel) : Config.get().segundosDosBlocos(nivel));
	}

	/** Durante a procura: só o bloco com o tempo. O nome aparece no começo e some. */
	private static void procura(GuiGraphicsExtractor g, EstadoPayload e, float t) {
		Sorteavel bloco = Tema.item(e, e.resultado());
		if (Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen) return; // Vai por cima da tela aberta.
		float restam = Math.max(0, e.total() - t);
		int segundos = Mth.ceil(restam / 20f);
		boolean urgente = segundos <= 5;
		float batida = 1 - (restam / 20f - (segundos - 1));
		if (urgente) bordaVermelha(g, 0.15f + 0.35f * (1 - batida));

		float u = ui(g);
		g.pose().pushMatrix();
		g.pose().translate(g.guiWidth() / 2f, u * (9 - 90 * (1 - Desenho.pop((t - 3) / 9f))));
		g.pose().scale(u);

		g.pose().pushMatrix();
		g.pose().translate(0, 17);
		g.pose().scale(urgente ? 1.18f - 0.18f * Desenho.suave(batida * 3) : 1);
		g.pose().pushMatrix();
		g.pose().scale(2.1f);
		g.fakeItem(new ItemStack(bloco.icone()), -8, -8);
		g.pose().popMatrix();
		g.pose().popMatrix();

		Desenho.contornado(g, minutos(segundos), 0, 36, 1.8f, urgente ? 0xFFFF5050 : 0xFFFFFFFF, 60);

		float a = Math.min(1, (90 - t) / 15f);

		if (a > 0) {
			float max = faixa(g) / u * 0.92f;
			Desenho.contornado(g, bloco.pt(), 0, 54, 1.3f, Desenho.alfa(0xFFFFFF, a), max);
			Desenho.contornado(g, bloco.en(), 0, 66, 0.8f, Desenho.alfa(0xD8D0E6, a), max);
		}

		g.pose().popMatrix();
	}

	/** Inventário, baú ou bancada aberta: mostra o item e o tempo em uma linha no alto, e a vitória por cima. */
	static void sobreInventario(GuiGraphicsExtractor g) {
		EstadoPayload e = EstadoCliente.atual;
		if (!Tema.deItens(e)) return;
		vitoriaDoCrafting(g, e);
		if (e.fase() != Fase.DESAFIO || e.situacao() != Situacao.JOGANDO) return;

		int segundos = Mth.ceil(Math.max(0, e.total() - EstadoCliente.passados) / 20f);
		float u = ui(g);
		g.pose().pushMatrix();
		g.pose().translate(g.guiWidth() / 2f, 4 * u);
		g.pose().scale(u);
		g.pose().pushMatrix();
		g.pose().translate(-18, 13);
		g.pose().scale(1.5f);
		g.fakeItem(new ItemStack(Tema.item(e, e.resultado()).icone()), -8, -8);
		g.pose().popMatrix();
		Desenho.contornado(g, minutos(segundos), 18, 5, 1.8f, segundos <= 5 ? 0xFFFF5050 : 0xFFFFFFFF, 44);
		g.pose().popMatrix();
	}

	/** Na Roleta de Crafting a vitória vem na hora em que o item fica pronto. */
	private static void vitoriaDoCrafting(GuiGraphicsExtractor g, EstadoPayload e) {
		if (!Tema.de(e, "crafting") || e.situacao() != Situacao.VENCEU) return;
		if (e.fase() == Fase.DESAFIO || e.fase() == Fase.INTERVALO) vitoria(g, "CONSEGUIU!", "YOU MADE IT!", EstadoCliente.desdeSituacao, e.rodada());
	}

	private static void titulo(GuiGraphicsExtractor g, String pt, String en, int rgb, float a) {
		float x = g.guiWidth() / 2f;
		float u = ui(g);
		float topo = Math.max(4, centroDaRoleta(g) - lado(g) / 2 - 27 * u);
		Desenho.contornado(g, pt, x, topo, 1.5f * u, Desenho.alfa(rgb, a), faixa(g) * 0.92f);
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

	/** "Não toque no verde!" no meio da tela, com os segundos para sair de cima. */
	private static void preparo(GuiGraphicsExtractor g, EstadoPayload e, Cor cor, float t) {
		float restam = Math.max(0, e.total() - t);
		int segundos = Mth.ceil(restam / 20f);
		float batida = 1 - (restam / 20f - (segundos - 1));
		bordaVermelha(g, 0.15f + 0.30f * (1 - batida));
		blocoDoTempo(g, e, cor, t, 0xFFFF3B3B, 1.18f - 0.18f * Desenho.suave(batida * 3));

		float u = ui(g);
		float max = faixa(g) / u * 0.94f;
		g.pose().pushMatrix();
		g.pose().translate(g.guiWidth() / 2f, g.guiHeight() * 0.36f);
		g.pose().scale(u * Math.max(0.01f, Desenho.pop((t - 4) / 9f)));
		Desenho.contornado(g, "NÃO TOQUE NO", 0, -24, 1.5f, 0xFFFF4A4A, max);
		Desenho.contornado(g, cor.pt + "!", 0, -9, 2.8f, claro(cor), max);
		Desenho.contornado(g, "DON'T TOUCH " + cor.en + "!", 0, 18, 1.1f, 0xFFFFFFFF, max);
		g.pose().popMatrix();
	}

	/** Enquanto a cor está proibida a tela fica limpa, só com o "VALENDO!" no começo. O aviso fixo é opcional. */
	private static void proibido(GuiGraphicsExtractor g, EstadoPayload e, Cor cor, float t) {
		boolean aviso = Config.get().morte_mostrar_aviso;

		if (aviso) {
			blocoDoTempo(g, e, cor, t + 100, 0xFFFF3B3B, 1);
			float u = ui(g);
			float max = faixa(g) / u * 0.92f;
			g.pose().pushMatrix();
			g.pose().translate(g.guiWidth() / 2f, u * 9);
			g.pose().scale(u);
			Desenho.contornado(g, "NÃO TOQUE NO", 0, 46, 0.9f, 0xFFFF5A5A, max);
			nome(g, cor, 56, 1.5f);
			g.pose().popMatrix();
		}

		if (t < 24) {
			float a = Math.min(1, (24 - t) / 8f);
			bordaVermelha(g, 0.5f * a);
			g.pose().pushMatrix();
			g.pose().translate(0, aviso ? g.guiHeight() * 0.22f : 0);
			cartaz(g, "VALENDO!", "GO!", 0xFF4A4A, a, Math.max(0.01f, Desenho.pop((t + 1) / 7f)), 0, 0);
			g.pose().popMatrix();
		}
	}

	private static void blocoDoTempo(GuiGraphicsExtractor g, EstadoPayload e, Cor cor, float entrada, int borda, float escala) {
		float restam = Math.max(0, e.total() - EstadoCliente.passados);
		float u = ui(g);
		g.pose().pushMatrix();
		g.pose().translate(g.guiWidth() / 2f, u * (29 - 90 * (1 - Desenho.pop((entrada - 3) / 9f))));
		g.pose().scale(u * escala);
		g.fill(-23, -23, 23, 23, 0xFF0E0B14);
		g.fill(-22, -22, 22, 22, borda);
		bloco(g, cor, restam / Math.max(1, e.total()));
		Desenho.contornado(g, Integer.toString(Mth.ceil(restam / 20f)), 1, -9, 2.4f, 0xFFFFFFFF, 36);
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
		EstadoPayload e = EstadoCliente.atual;
		if (e == null || e.situacao() != Situacao.ESMAGADO && e.situacao() != Situacao.TOCOU) return;
		float t = EstadoCliente.desdeSituacao;
		float u = ui(g);
		float max = faixa(g) / u * 0.92f;
		g.pose().pushMatrix();
		g.pose().translate(g.guiWidth() / 2f, g.guiHeight() * 0.87f);
		g.pose().rotate(-0.06f);
		g.pose().scale(u * (3 - 2 * Desenho.suave(t / 6f)));

		if (e.situacao() == Situacao.ESMAGADO) {
			Desenho.contornado(g, "ESMAGADO!", 0, -14, 2.6f, 0xFFFF4040, max);
			Desenho.contornado(g, "CRUSHED!", 0, 11, 1.2f, 0xFFFFFFFF, max);
		} else {
			Block bloco = BuiltInRegistries.BLOCK.getOptional(Identifier.parse(e.culpado())).orElse(Blocks.AIR);
			ItemStack item = new ItemStack(bloco);
			float desvio = item.isEmpty() ? 0 : 11;
			if (!item.isEmpty()) g.fakeItem(item, -50, -25);
			Desenho.contornado(g, "VOCÊ TOCOU EM", desvio, -20, 1.1f, 0xFFFFFFFF, max - 22);
			Desenho.contornado(g, bloco.getName().getString().toUpperCase(Locale.ROOT), 0, -7, 2, claro(Cor.TODAS[Mth.clamp(e.resultado(), 0, 11)]), max);
			Desenho.contornado(g, "YOU TOUCHED IT!", 0, 13, 0.9f, 0xFFFFFFFF, max);
		}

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

	static float ruido(int n) {
		n = n * 0x9E3779B1;
		n ^= n >>> 15;
		n *= 0x85EBCA77;
		n ^= n >>> 13;
		return (n & 0xFFFF) / 65535f;
	}
}
