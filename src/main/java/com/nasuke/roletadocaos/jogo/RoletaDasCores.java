package com.nasuke.roletadocaos.jogo;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

import com.nasuke.roletadocaos.Config;
import com.nasuke.roletadocaos.cor.ClassificadorDeCores;
import com.nasuke.roletadocaos.cor.Cor;

/** Esteja sobre um bloco da cor sorteada quando o tempo zerar. Sorteio puro: as 12 cores têm a mesma chance. */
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

	@Override
	public boolean fica(BlockState bloco, BlockGetter mundo, BlockPos pos, int resultado) {
		return ClassificadorDeCores.doBloco(bloco, mundo, pos).contains(Cor.TODAS[resultado]);
	}
}
