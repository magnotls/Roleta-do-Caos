package com.nasuke.roletadocaos;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import net.fabricmc.loader.api.FabricLoader;

/** Ajustes em config/roletadocaos.json. Tempos em segundos, volumes de 0 a 1. */
public class Config {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static Config atual = new Config();

	public double giro_segundos = 6;
	public double revelacao_segundos = 2;
	public double cores_desafio_segundos = 30;
	public double resultado_segundos = 4;
	public double intervalo_segundos = 5;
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
				Config lida = GSON.fromJson(Files.readString(arquivo), Config.class);
				if (lida != null) atual = lida;
			}
		} catch (IOException | JsonParseException e) {
			// Não sobrescreve o arquivo do jogador: só avisa e usa os valores padrão.
			RoletaDoCaos.LOG.error("config/roletadocaos.json está com erro; usando os valores padrão", e);
			atual.limitar();
			return;
		}

		atual.limitar();

		try {
			Files.createDirectories(arquivo.getParent());
			Files.writeString(arquivo, GSON.toJson(atual));
		} catch (IOException e) {
			RoletaDoCaos.LOG.warn("Não deu para salvar config/roletadocaos.json", e);
		}
	}

	private void limitar() {
		giro_segundos = Math.clamp(giro_segundos, 2, 30);
		revelacao_segundos = Math.clamp(revelacao_segundos, 0.5, 15);
		cores_desafio_segundos = Math.clamp(cores_desafio_segundos, 3, 3600);
		resultado_segundos = Math.clamp(resultado_segundos, 1, 60);
		intervalo_segundos = Math.clamp(intervalo_segundos, 0.5, 600);
		volume_interface = Math.clamp(volume_interface, 0, 1);
		volume_efeitos = Math.clamp(volume_efeitos, 0, 1);
		tamanho_roleta = Math.clamp(tamanho_roleta, 0.4, 1.3);
	}
}
