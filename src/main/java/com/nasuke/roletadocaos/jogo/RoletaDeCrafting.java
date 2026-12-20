package com.nasuke.roletadocaos.jogo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

import com.nasuke.roletadocaos.Config;

/**
 * Fabrique o item sorteado antes de o tempo acabar. Ganha no instante em que fabrica; no zero, quem não
 * conseguiu vê tudo sumir, sem nenhum bloco para salvar.
 *
 * <p>Usa a estatística "itens fabricados" do próprio jogo: achar, ganhar ou já ter o item não conta.
 */
public final class RoletaDeCrafting extends RoletaDeItens<ItemSorteavel> {
	public static final RoletaDeCrafting INSTANCIA = new RoletaDeCrafting();

	private final Map<UUID, Integer> antes = new HashMap<>();
	private List<Item> aceitos = List.of();

	private RoletaDeCrafting() {
		super(ItemSorteavel.TODOS);
	}

	@Override
	public String id() {
		return "crafting";
	}

	@Override
	protected boolean serve(ItemStack pilha, ItemSorteavel alvo) {
		return alvo.aceita(pilha);
	}

	@Override
	public int ticksDoDesafio(int resultado) {
		return Config.ticks(Config.get().segundosDoCrafting(lista.get(resultado).nivel()));
	}

	@Override
	public void valendo(List<ServerPlayer> jogadores, int resultado) {
		aceitos = lista.get(resultado).itens();
		antes.clear();
		for (ServerPlayer jogador : jogadores) antes.put(jogador.getUUID(), fabricados(jogador));
	}

	private int fabricados(ServerPlayer jogador) {
		int total = 0;
		for (Item item : aceitos) total += jogador.getStats().getValue(Stats.ITEM_CRAFTED.get(item));
		return total;
	}

	@Override
	public boolean venceNaHora() {
		return true;
	}

	@Override
	public boolean cumpriu(ServerPlayer jogador, int resultado) {
		return fabricados(jogador) > antes.getOrDefault(jogador.getUUID(), Integer.MAX_VALUE);
	}

	@Override
	public boolean fica(BlockState bloco, BlockGetter mundo, BlockPos pos, int resultado) {
		return false;
	}
}
