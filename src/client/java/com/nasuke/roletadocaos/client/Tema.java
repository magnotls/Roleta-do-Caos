package com.nasuke.roletadocaos.client;

import net.minecraft.util.Mth;

import com.nasuke.roletadocaos.cor.Cor;
import com.nasuke.roletadocaos.jogo.BlocoSorteavel;
import com.nasuke.roletadocaos.rede.EstadoPayload;

/** O que muda de uma roleta para outra no visual. */
final class Tema {
	private Tema() {
	}

	static boolean de(EstadoPayload e, String modalidade) {
		return e != null && e.modalidade().equals(modalidade);
	}

	static BlocoSorteavel bloco(int valor) {
		return BlocoSorteavel.TODOS.get(Mth.clamp(valor, 0, BlocoSorteavel.TODOS.size() - 1));
	}

	/** Cor de uma fatia: a própria cor, ou a dificuldade na roleta dos blocos. */
	static int rgb(EstadoPayload e, int valor, int fatia) {
		if (!de(e, "blocos")) return Cor.TODAS[Mth.clamp(valor, 0, Cor.TODAS.length - 1)].rgb;
		return Desenho.misturar(bloco(valor).nivel().rgb, 0x000000, fatia % 2 == 0 ? 0.10f : 0.30f);
	}
}
