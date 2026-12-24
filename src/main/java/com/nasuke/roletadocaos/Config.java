package com.nasuke.roletadocaos;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

import net.fabricmc.loader.api.FabricLoader;

import com.nasuke.roletadocaos.jogo.Nivel;

/** Ajustes em config/roletadocaos.json. Tempos em segundos, volumes de 0 a 1. */
public class Config {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static Config atual = new Config();

	/** Controle interno: permite atualizar valores padrão antigos sem mexer no que o jogador mudou. */
	public int versao = 4;
	/** Tempo para achar a cor na Troll Color. */
	public double troll_desafio_segundos = 15;
	/** Espera escondida (sem nada na tela nem som) entre o comando com escolha e o começo da roleta. */
	public double espera_comando_segundos = 5;
	/** A Roleta da Morte, no sorteio, só gira quando há pelo menos esta quantidade de cores por perto. */
	public int morte_minimo_de_cores = 3;
	public double giro_segundos = 6;
	public double revelacao_segundos = 2;
	public double cores_desafio_segundos = 15;
	/** Quanto tempo o buraco fica aberto antes de o mundo voltar. */
	public double buraco_segundos = 10;
	public double intervalo_segundos = 10;
	/** Roleta da Morte: tempo para sair de cima da cor antes de valer. */
	public double morte_preparo_segundos = 5;
	/** Roleta da Morte: por quanto tempo a cor fica proibida. */
	public double morte_segundos = 60;
	public double morte_intervalo_segundos = 10;
	/** Roleta da Morte: mantém a cor e o cronômetro na tela enquanto ela está proibida. */
	public boolean morte_mostrar_aviso = false;
	/** Roleta dos Blocos: tempo de cada dificuldade. */
	public double blocos_facil_segundos = 30;
	public double blocos_medio_segundos = 120;
	public double blocos_dificil_segundos = 300;
	/** Roleta de Crafting: tempo de cada dificuldade. */
	public double crafting_facil_segundos = 60;
	public double crafting_medio_segundos = 240;
	public double crafting_dificil_segundos = 600;
	/** Sempre meio-dia e sem chuva, com ou sem roleta ligada. */
	public boolean sempre_dia = true;
	/** Todos enxergam no escuro, com ou sem roleta ligada. */
	public boolean visao_noturna = true;
	/** Roletas de Blocos e de Crafting: chance (0 a 1) de um giro deixar de fora o que já está na mochila. */
	public double blocos_evitar_mochila = 0.7;
	/** Lado do quadrado que some em volta de cada jogador, em blocos. 16 = uma chunk, 32 = quatro chunks. */
	public int buraco_tamanho = 25;
	/** Liga sozinho o keep_inventory do jogo: ninguém perde itens nem experiência, morra de quê morrer. */
	public boolean manter_inventario = true;
	/** Estar na água conta como azul e estar na lava conta como laranja. */
	public boolean liquidos_contam = true;
	public double volume_interface = 0.7;
	public double volume_efeitos = 0.9;
	/** 1 = tamanho normal da roleta na tela. */
	public double tamanho_roleta = 1;

	public static Config get() {
		return atual;
	}

	public static int ticks(double segundos) {
		return Math.max(1, (int) Math.round(segundos * 20));
	}

	public static void carregar() {
		Path arquivo = FabricLoader.getInstance().getConfigDir().resolve("roletadocaos.json");

		try {
			if (Files.exists(arquivo)) {
				JsonObject json = GSON.fromJson(Files.readString(arquivo), JsonObject.class);

				if (json != null) {
					atual = GSON.fromJson(json, Config.class);
					int versaoLida = json.has("versao") ? json.get("versao").getAsInt() : 1;
					if (versaoLida < 2) atual.atualizarDaPrimeiraVersao();
					if (versaoLida < 3 && atual.buraco_tamanho == 16) atual.buraco_tamanho = 25;

					if (versaoLida < 4) {
						if (atual.intervalo_segundos == 3) atual.intervalo_segundos = 10;
						if (atual.morte_intervalo_segundos == 15) atual.morte_intervalo_segundos = 10;
					}

					atual.versao = 4;
				}
			}
		} catch (IOException | JsonParseException e) {
			// Não sobrescreve o arquivo do jogador: só avisa e usa os valores padrão.
			RoletaDoCaos.LOG.error("config/roletadocaos.json está com erro; usando os valores padrão", e);
			atual.limitar();
			return;
		}

		salvar();
	}

	public static void salvar() {
		Path arquivo = FabricLoader.getInstance().getConfigDir().resolve("roletadocaos.json");
		atual.limitar();

		try {
			Files.createDirectories(arquivo.getParent());
			Files.writeString(arquivo, GSON.toJson(atual));
		} catch (IOException e) {
			RoletaDoCaos.LOG.warn("Não deu para salvar config/roletadocaos.json", e);
		}
	}

	public double segundosDosBlocos(Nivel nivel) {
		return switch (nivel) {
			case FACIL -> blocos_facil_segundos;
			case MEDIO -> blocos_medio_segundos;
			case DIFICIL -> blocos_dificil_segundos;
		};
	}

	public double segundosDoCrafting(Nivel nivel) {
		return switch (nivel) {
			case FACIL -> crafting_facil_segundos;
			case MEDIO -> crafting_medio_segundos;
			case DIFICIL -> crafting_dificil_segundos;
		};
	}

	private void atualizarDaPrimeiraVersao() {
		if (cores_desafio_segundos == 30) cores_desafio_segundos = 15;
		if (intervalo_segundos == 5) intervalo_segundos = 3;
	}

	private void limitar() {
		giro_segundos = Math.clamp(giro_segundos, 2, 30);
		revelacao_segundos = Math.clamp(revelacao_segundos, 0.5, 15);
		cores_desafio_segundos = Math.clamp(cores_desafio_segundos, 3, 3600);
		morte_preparo_segundos = Math.clamp(morte_preparo_segundos, 0.5, 60);
		morte_segundos = Math.clamp(morte_segundos, 3, 3600);
		morte_intervalo_segundos = Math.clamp(morte_intervalo_segundos, 0.5, 600);
		blocos_facil_segundos = Math.clamp(blocos_facil_segundos, 3, 3600);
		blocos_medio_segundos = Math.clamp(blocos_medio_segundos, 3, 3600);
		blocos_dificil_segundos = Math.clamp(blocos_dificil_segundos, 3, 3600);
		crafting_facil_segundos = Math.clamp(crafting_facil_segundos, 3, 7200);
		crafting_medio_segundos = Math.clamp(crafting_medio_segundos, 3, 7200);
		crafting_dificil_segundos = Math.clamp(crafting_dificil_segundos, 3, 7200);
		blocos_evitar_mochila = Math.clamp(blocos_evitar_mochila, 0, 1);
		buraco_segundos = Math.clamp(buraco_segundos, 1, 300);
		buraco_tamanho = Math.clamp(buraco_tamanho, 4, 48);
		intervalo_segundos = Math.clamp(intervalo_segundos, 0.5, 600);
		volume_interface = Math.clamp(volume_interface, 0, 1);
		volume_efeitos = Math.clamp(volume_efeitos, 0, 1);
		tamanho_roleta = Math.clamp(tamanho_roleta, 0.4, 1.3);
	}
}
