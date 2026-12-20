package com.nasuke.roletadocaos.jogo;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

import com.nasuke.roletadocaos.Config;

/**
 * Esteja em cima do bloco sorteado quando o tempo zerar. Vale o que já estava no mundo e o que o jogador colocar.
 */
public final class RoletaDosBlocos extends RoletaDeItens<BlocoSorteavel> {
	public static final RoletaDosBlocos INSTANCIA = new RoletaDosBlocos();

	private RoletaDosBlocos() {
		super(BlocoSorteavel.TODOS);
	}

	@Override
	public String id() {
		return "blocos";
	}

	@Override
	protected boolean serve(ItemStack pilha, BlocoSorteavel alvo) {
		return pilha.getItem() instanceof BlockItem item && alvo.aceita().test(item.getBlock().defaultBlockState());
	}

	@Override
	public int ticksDoDesafio(int resultado) {
		return Config.ticks(Config.get().segundosDosBlocos(lista.get(resultado).nivel()));
	}

	@Override
	public boolean cumpriu(ServerPlayer jogador, int resultado) {
		return jogador.onGround() && lista.get(resultado).aceita().test(jogador.level().getBlockState(jogador.getOnPos()));
	}

	@Override
	public boolean fica(BlockState bloco, BlockGetter mundo, BlockPos pos, int resultado) {
		return lista.get(resultado).aceita().test(bloco);
	}
}
