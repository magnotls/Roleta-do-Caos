package com.nasuke.roletadocaos.jogo;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;

/** Regras de uma roleta. O ciclo (giro, tempo, castigo) é do {@link Gerenciador}. */
public interface Modalidade {
	String id();

	int sortear(RandomSource sorte);

	int ticksDoDesafio();

	/** Verdadeiro quando o jogador já cumpriu o desafio sorteado. */
	boolean cumpriu(ServerPlayer jogador, int resultado);
}
