package com.nasuke.roletadocaos.client;

import java.util.List;

import net.minecraft.util.Mth;

import com.nasuke.roletadocaos.cor.Cor;
import com.nasuke.roletadocaos.jogo.BlocoSorteavel;
import com.nasuke.roletadocaos.jogo.ItemSorteavel;
import com.nasuke.roletadocaos.jogo.Sorteavel;
import com.nasuke.roletadocaos.rede.EstadoPayload;

/** O que muda de uma roleta para outra no visual. */
final class Tema {
	private Tema() {
	}

	static boolean de(EstadoPayload e, String modalidade) {
		return e != null && e.modalidade().equals(modalidade);
	}

	/** Roletas cujas fatias são blocos ou itens, e não cores. */
	static boolean deItens(EstadoPayload e) {
		return de(e, "blocos") || de(e, "crafting");
	}

	static Sorteavel item(EstadoPayload e, int valor) {
		List<? extends Sorteavel> lista = de(e, "crafting") ? ItemSorteavel.TODOS : BlocoSorteavel.TODOS;
		return lista.get(Mth.clamp(valor, 0, lista.size() - 1));
	}

	/** Cor de uma fatia: a própria cor, ou a dificuldade nas roletas de blocos e de crafting. */
	static int rgb(EstadoPayload e, int valor, int fatia) {
		if (!deItens(e)) return Cor.TODAS[Mth.clamp(valor, 0, Cor.TODAS.length - 1)].rgb;
		return Desenho.misturar(item(e, valor).nivel().rgb, 0x000000, fatia % 2 == 0 ? 0.10f : 0.30f);
	}
}
