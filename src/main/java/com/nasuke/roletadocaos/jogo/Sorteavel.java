package com.nasuke.roletadocaos.jogo;

import net.minecraft.world.level.ItemLike;

/** O que a tela precisa saber de um bloco ou item que pode sair na roleta. */
public interface Sorteavel {
	String pt();

	String en();

	Nivel nivel();

	ItemLike icone();
}
