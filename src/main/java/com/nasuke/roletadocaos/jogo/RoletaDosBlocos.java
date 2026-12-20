package com.nasuke.roletadocaos.jogo;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

import com.nasuke.roletadocaos.Config;

/**
 * Esteja em cima do bloco sorteado quando o tempo zerar. Vale o que já estava no mundo e o que o jogador colocar.
 *
 * <p>Cada giro tem 10 blocos: 5 fáceis, 3 médios e 2 difíceis, todos com a mesma chance.
 */
public final class RoletaDosBlocos implements Modalidade {
	public static final RoletaDosBlocos INSTANCIA = new RoletaDosBlocos();

	private static final int[] POR_NIVEL = {5, 3, 2};
	private static final int FATIAS = 10;
	private int ultimo = -1;

	private RoletaDosBlocos() {
	}

	@Override
	public String id() {
		return "blocos";
	}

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

		for (int i = 0; i < BlocoSorteavel.TODOS.size(); i++) {
			BlocoSorteavel bloco = BlocoSorteavel.TODOS.get(i);
			if (bloco.nivel() == nivel && i != ultimo && donos.stream().noneMatch(j -> temNaMochila(j, bloco))) opcoes.add(i);
		}

		return opcoes;
	}

	private static boolean temNaMochila(ServerPlayer jogador, BlocoSorteavel bloco) {
		for (int i = 0; i < jogador.getInventory().getContainerSize(); i++) {
			ItemStack pilha = jogador.getInventory().getItem(i);
			if (pilha.getItem() instanceof BlockItem item && bloco.aceita().test(item.getBlock().defaultBlockState())) return true;
		}

		return false;
	}

	@Override
	public int ticksDoDesafio(int resultado) {
		Config config = Config.get();

		return Config.ticks(switch (BlocoSorteavel.TODOS.get(resultado).nivel()) {
			case FACIL -> config.blocos_facil_segundos;
			case MEDIO -> config.blocos_medio_segundos;
			case DIFICIL -> config.blocos_dificil_segundos;
		});
	}

	@Override
	public int ticksDoIntervalo() {
		return Config.ticks(Config.get().intervalo_segundos);
	}

	@Override
	public boolean cumpriu(ServerPlayer jogador, int resultado) {
		return jogador.onGround() && BlocoSorteavel.TODOS.get(resultado).aceita().test(jogador.level().getBlockState(jogador.getOnPos()));
	}

	@Override
	public boolean fica(BlockState bloco, BlockGetter mundo, BlockPos pos, int resultado) {
		return BlocoSorteavel.TODOS.get(resultado).aceita().test(bloco);
	}
}
