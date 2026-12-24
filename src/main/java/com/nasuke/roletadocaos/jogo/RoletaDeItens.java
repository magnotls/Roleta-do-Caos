package com.nasuke.roletadocaos.jogo;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

import com.nasuke.roletadocaos.Config;

/**
 * Parte comum das roletas de Blocos e de Crafting: cada giro tem 10 fatias iguais, com 5 fáceis, 3 médias
 * e 2 difíceis, e o mesmo resultado nunca sai duas vezes seguidas.
 */
public abstract class RoletaDeItens<T extends Sorteavel> implements Modalidade {
	private static final int[] POR_NIVEL = {5, 3, 2};
	private static final int FATIAS = 10;

	protected final List<T> lista;
	private int ultimo = -1;

	protected RoletaDeItens(List<T> lista) {
		this.lista = lista;
	}

	/** Verdadeiro se esta pilha da mochila já resolve o desafio. */
	protected abstract boolean serve(ItemStack pilha, T alvo);

	@Override
	public void comecar() {
		ultimo = -1;
	}

	@Override
	public Sorteio sortear(List<ServerPlayer> jogadores, RandomSource sorte, int forcado) {
		// Na maioria dos giros, o que já está na mochila fica de fora.
		boolean evitar = sorte.nextFloat() < Config.get().blocos_evitar_mochila;
		List<Integer> escolhidos = new ArrayList<>();

		for (Nivel nivel : Nivel.values()) {
			List<Integer> opcoes = opcoes(nivel, evitar ? jogadores : List.of());
			// Mochila cheia de coisa: se faltar opção, completa com o que houver.
			if (opcoes.size() < POR_NIVEL[nivel.ordinal()]) opcoes = opcoes(nivel, List.of());

			for (int i = 0; i < POR_NIVEL[nivel.ordinal()]; i++) escolhidos.add(opcoes.remove(sorte.nextInt(opcoes.size())));
		}

		if (forcado >= 0 && !escolhidos.contains(forcado)) escolhidos.set(0, forcado);

		for (int i = escolhidos.size() - 1; i > 0; i--) {
			int j = sorte.nextInt(i + 1);
			escolhidos.set(i, escolhidos.set(j, escolhidos.get(i)));
		}

		int parada = forcado >= 0 ? escolhidos.indexOf(forcado) : sorte.nextInt(FATIAS);
		float tamanho = 360f / FATIAS;
		List<Sorteio.Fatia> fatias = escolhidos.stream().map(i -> new Sorteio.Fatia(i, tamanho)).toList();
		ultimo = escolhidos.get(parada);
		return new Sorteio(ultimo, tamanho * (parada + 0.08f + 0.84f * sorte.nextFloat()), fatias);
	}

	private List<Integer> opcoes(Nivel nivel, List<ServerPlayer> donos) {
		List<Integer> opcoes = new ArrayList<>();

		for (int i = 0; i < lista.size(); i++) {
			T alvo = lista.get(i);
			if (alvo.nivel() == nivel && i != ultimo && donos.stream().noneMatch(j -> temNaMochila(j, alvo))) opcoes.add(i);
		}

		return opcoes;
	}

	private boolean temNaMochila(ServerPlayer jogador, T alvo) {
		for (int i = 0; i < jogador.getInventory().getContainerSize(); i++) {
			ItemStack pilha = jogador.getInventory().getItem(i);
			if (!pilha.isEmpty() && serve(pilha, alvo)) return true;
		}

		return false;
	}

	/** Posição na lista do item com este nome (português ou inglês, sem ligar para acentos e maiúsculas), ou -1. */
	public int indice(String nome) {
		String procurado = simples(nome);
		for (int i = 0; i < lista.size(); i++) {
			if (simples(lista.get(i).pt()).equals(procurado) || simples(lista.get(i).en()).equals(procurado)) return i;
		}
		return -1;
	}

	public List<String> nomes() {
		return lista.stream().map(Sorteavel::pt).map(n -> n.toLowerCase(java.util.Locale.ROOT)).toList();
	}

	static String simples(String s) {
		return java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "")
				.toLowerCase(java.util.Locale.ROOT).replace('_', ' ').trim().replaceAll("\\s+", " ");
	}

	@Override
	public int ticksDoIntervalo() {
		return Config.ticks(Config.get().intervalo_segundos);
	}
}
