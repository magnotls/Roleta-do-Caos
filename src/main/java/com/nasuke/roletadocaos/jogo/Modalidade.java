package com.nasuke.roletadocaos.jogo;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/** Regras de uma roleta. O ciclo (giro, tempo, castigo) é do {@link Gerenciador}. */
public interface Modalidade {
	String id();

	int sortear(RandomSource sorte);

	int ticksDoDesafio();

	/** Verdadeiro quando o jogador está cumprindo o desafio agora. O que vale é a resposta no zero. */
	boolean cumpriu(ServerPlayer jogador, int resultado);

	/** Verdadeiro para os blocos que a onda deixa no lugar. */
	boolean fica(BlockState bloco, BlockGetter mundo, BlockPos pos, int resultado);
}
