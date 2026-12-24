package com.nasuke.roletadocaos.jogo;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/** Regras de uma roleta. O ciclo (giro, tempo, castigo) é do {@link Gerenciador}. */
public interface Modalidade {
	String id();

	/** Chamado quando a roleta é ligada: esquece o que houve na partida anterior. */
	default void comecar() {
	}

	/** @param forcado cor obrigatória (só nos testes) ou -1 */
	Sorteio sortear(List<ServerPlayer> jogadores, RandomSource sorte, int forcado);

	int ticksDoDesafio(int resultado);

	/**
	 * Verdadeiro quando já dá para girar. A Roleta da Morte, no sorteio, espera ter cores suficientes por perto.
	 *
	 * @param forcado resultado escolhido por comando, ou -1
	 */
	default boolean podeGirar(List<ServerPlayer> jogadores, int forcado) {
		return true;
	}

	int ticksDoIntervalo();

	/** Verdadeiro nas roletas em que a cor sorteada é para evitar. */
	default boolean proibida() {
		return false;
	}

	/** Verdadeiro quando o jogador está cumprindo o desafio agora. O que vale é a resposta no zero. */
	default boolean cumpriu(ServerPlayer jogador, int resultado) {
		return true;
	}

	/** Chamado quando o tempo do desafio começa a contar. */
	default void valendo(List<ServerPlayer> jogadores, int resultado) {
	}

	/** Verdadeiro quando cumprir o desafio já encerra a rodada do jogador, sem esperar o zero. */
	default boolean venceNaHora() {
		return false;
	}

	/** Verdadeiro para os blocos que a onda deixa no lugar. */
	default boolean fica(BlockState bloco, BlockGetter mundo, BlockPos pos, int resultado) {
		return true;
	}

	/** Bloco proibido em que o jogador está encostando, ou nulo. */
	default BlockState tocando(ServerPlayer jogador, int resultado) {
		return null;
	}
}
