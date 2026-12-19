package com.nasuke.roletadocaos.teste;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import net.fabricmc.fabric.api.gametest.v1.GameTest;

import com.nasuke.roletadocaos.cor.ClassificadorDeCores;
import com.nasuke.roletadocaos.cor.Cor;
import com.nasuke.roletadocaos.jogo.RoletaDasCores;

public class CoresGameTest {
	@GameTest
	public void blocosConhecidos(GameTestHelper h) {
		Map<Block, Cor> esperado = Map.ofEntries(
				Map.entry(Blocks.GRASS_BLOCK, Cor.VERDE), Map.entry(Blocks.DIRT, Cor.MARROM), Map.entry(Blocks.STONE, Cor.CINZA),
				Map.entry(Blocks.SAND, Cor.AMARELO), Map.entry(Blocks.OAK_PLANKS, Cor.MARROM), Map.entry(Blocks.OBSIDIAN, Cor.PRETO),
				Map.entry(Blocks.SNOW_BLOCK, Cor.BRANCO), Map.entry(Blocks.TNT, Cor.VERMELHO), Map.entry(Blocks.PUMPKIN, Cor.LARANJA),
				Map.entry(Blocks.DIAMOND_BLOCK, Cor.CIANO), Map.entry(Blocks.LAPIS_BLOCK, Cor.AZUL), Map.entry(Blocks.AMETHYST_BLOCK, Cor.ROXO),
				Map.entry(Blocks.CHERRY_LEAVES, Cor.ROSA), Map.entry(Blocks.TUFF, Cor.CINZA), Map.entry(Blocks.CALCITE, Cor.BRANCO));

		esperado.forEach((bloco, cor) -> h.assertTrue(
				ClassificadorDeCores.doBloco(bloco.defaultBlockState(), h.getLevel(), BlockPos.ZERO).contains(cor), bloco + " deveria ser " + cor));
		h.assertTrue(ClassificadorDeCores.doBloco(Blocks.GLASS.defaultBlockState(), h.getLevel(), BlockPos.ZERO).isEmpty(), "vidro não tem cor");
		h.succeed();
	}

	/** Não falha: imprime a tabela completa para conferência. */
	@GameTest
	public void listarTodos(GameTestHelper h) {
		for (Block b : BuiltInRegistries.BLOCK) {
			System.out.println("CORES|" + BuiltInRegistries.BLOCK.getKey(b).getPath() + "|"
					+ String.format("%06x", b.defaultBlockState().getMapColor(h.getLevel(), BlockPos.ZERO).col) + "|"
					+ ClassificadorDeCores.doBloco(b.defaultBlockState(), h.getLevel(), BlockPos.ZERO));
		}

		h.succeed();
	}

	@GameTest
	public void sorteioUniforme(GameTestHelper h) {
		int[] vezes = new int[12];
		RandomSource sorte = RandomSource.create(42);
		for (int i = 0; i < 120_000; i++) vezes[RoletaDasCores.INSTANCIA.sortear(sorte)]++;
		for (int i = 0; i < 12; i++) h.assertTrue(Math.abs(vezes[i] - 10_000) < 500, Cor.TODAS[i] + " saiu " + vezes[i] + " vezes");
		h.succeed();
	}
}
