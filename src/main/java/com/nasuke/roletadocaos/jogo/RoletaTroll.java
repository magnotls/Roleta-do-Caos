package com.nasuke.roletadocaos.jogo;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

import com.nasuke.roletadocaos.Config;
import com.nasuke.roletadocaos.cor.ClassificadorDeCores;
import com.nasuke.roletadocaos.cor.Cor;

/**
 * Troll Color: igual à Roleta das Cores, mas em vez do disco aparecem palavras trocando no meio da tela.
 * Pelo comando dá para trocar o nome da cor por uma palavra qualquer ("COCÔ" no lugar de "MARROM").
 */
public final class RoletaTroll implements Modalidade {
	public static final RoletaTroll INSTANCIA = new RoletaTroll();

	private RoletaTroll() {
	}

	@Override
	public String id() {
		return "troll";
	}

	@Override
	public Sorteio sortear(List<ServerPlayer> jogadores, RandomSource sorte, int forcado) {
		int cor = forcado >= 0 ? forcado : sorte.nextInt(Cor.TODAS.length);
		return new Sorteio(cor, 30 * (cor + sorte.nextFloat() * 0.84f - 0.42f), List.of());
	}

	@Override
	public int ticksDoIntervalo() {
		return Config.ticks(Config.get().intervalo_segundos);
	}

	@Override
	public int ticksDoDesafio(int resultado) {
		return Config.ticks(Config.get().troll_desafio_segundos);
	}

	@Override
	public boolean cumpriu(ServerPlayer jogador, int resultado) {
		return ClassificadorDeCores.sobOsPes(jogador).contains(Cor.TODAS[resultado]);
	}

	@Override
	public boolean fica(BlockState bloco, BlockGetter mundo, BlockPos pos, int resultado) {
		return ClassificadorDeCores.doBloco(bloco, mundo, pos).contains(Cor.TODAS[resultado]);
	}
}
