package com.nasuke.roletadocaos.jogo;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;

import com.nasuke.roletadocaos.Config;
import com.nasuke.roletadocaos.cor.ClassificadorDeCores;
import com.nasuke.roletadocaos.cor.Cor;

/** Encontre um bloco da cor sorteada e pise nele. Sorteio puro: as 12 cores têm a mesma chance. */
public final class RoletaDasCores implements Modalidade {
	public static final RoletaDasCores INSTANCIA = new RoletaDasCores();

	private RoletaDasCores() {
	}

	@Override
	public String id() {
		return "cores";
	}

	@Override
	public int sortear(RandomSource sorte) {
		return sorte.nextInt(Cor.TODAS.length);
	}

	@Override
	public int ticksDoDesafio() {
		return Config.ticks(Config.get().cores_desafio_segundos);
	}

	@Override
	public boolean cumpriu(ServerPlayer jogador, int resultado) {
		return ClassificadorDeCores.sobOsPes(jogador).contains(Cor.TODAS[resultado]);
	}
}
