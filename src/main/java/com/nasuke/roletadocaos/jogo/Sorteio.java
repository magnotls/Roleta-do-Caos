package com.nasuke.roletadocaos.jogo;

import java.util.List;

/**
 * O resultado de um giro.
 *
 * @param cor     índice da cor (ou do bloco) que saiu
 * @param graus   ponto do disco, em graus a partir do topo no sentido horário, que para no ponteiro
 * @param fatias  fatias em ordem, começando no topo; vazio quando é a roleta padrão de 12 fatias iguais
 */
public record Sorteio(int cor, float graus, List<Fatia> fatias) {
	public static final Sorteio NENHUM = new Sorteio(0, 0, List.of());

	public record Fatia(int cor, float graus) {
	}
}
