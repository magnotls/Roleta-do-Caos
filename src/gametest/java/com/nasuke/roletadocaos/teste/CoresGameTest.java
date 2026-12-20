package com.nasuke.roletadocaos.teste;

import java.util.Map;
import java.util.Set;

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
	private static void exatas(GameTestHelper h, Block bloco, Cor... cores) {
		Set<Cor> achadas = ClassificadorDeCores.doBloco(bloco.defaultBlockState(), h.getLevel(), BlockPos.ZERO);
		h.assertTrue(achadas.equals(Set.of(cores)), bloco + " deveria ser " + Set.of(cores) + ", mas é " + achadas);
	}

	/** Decisões combinadas com o Nasuke: não mudar sem querer. */
	@GameTest
	public void blocosCombinados(GameTestHelper h) {
		exatas(h, Blocks.DEEPSLATE, Cor.PRETO);
		exatas(h, Blocks.REDSTONE_ORE, Cor.CINZA, Cor.VERMELHO);
		exatas(h, Blocks.DEEPSLATE_REDSTONE_ORE, Cor.PRETO, Cor.VERMELHO);
		exatas(h, Blocks.GOLD_ORE, Cor.CINZA, Cor.AMARELO);
		exatas(h, Blocks.IRON_ORE, Cor.CINZA, Cor.LARANJA);
		exatas(h, Blocks.COAL_ORE, Cor.CINZA, Cor.PRETO);
		exatas(h, Blocks.DIAMOND_ORE, Cor.CINZA, Cor.CIANO);
		exatas(h, Blocks.EMERALD_ORE, Cor.CINZA, Cor.VERDE);
		exatas(h, Blocks.LAPIS_ORE, Cor.CINZA, Cor.AZUL);
		exatas(h, Blocks.REDSTONE_WIRE, Cor.VERMELHO);
		exatas(h, Blocks.REDSTONE_BLOCK, Cor.VERMELHO);
		exatas(h, Blocks.GOLD_BLOCK, Cor.AMARELO);
		exatas(h, Blocks.GRASS_BLOCK, Cor.VERDE);
		exatas(h, Blocks.DIRT, Cor.MARROM);
		exatas(h, Blocks.STONE, Cor.CINZA);
		exatas(h, Blocks.DIORITE, Cor.BRANCO);
		exatas(h, Blocks.SAND, Cor.AMARELO);
		exatas(h, Blocks.TNT, Cor.VERMELHO);
		exatas(h, Blocks.PUMPKIN, Cor.LARANJA);
		exatas(h, Blocks.MYCELIUM, Cor.ROXO);
		exatas(h, Blocks.POPPY, Cor.VERMELHO);
		exatas(h, Blocks.CHERRY_PLANKS, Cor.ROSA);
		exatas(h, Blocks.GLASS);
		h.succeed();
	}

	/** Nenhum bloco do jogo pode ficar de fora da tabela. */
	@GameTest
	public void todosNaTabela(GameTestHelper h) {
		for (Block b : BuiltInRegistries.BLOCK) {
			var id = BuiltInRegistries.BLOCK.getKey(b);
			h.assertTrue(!id.getNamespace().equals("minecraft") || ClassificadorDeCores.naTabela(b), id + " não está em cores_dos_blocos.json");
		}

		h.succeed();
	}

	/** Se a cor está no nome em inglês, ela conta. */
	@GameTest
	public void corNoNome(GameTestHelper h) {
		Map<String, Cor> nomes = Map.ofEntries(Map.entry("red", Cor.VERMELHO), Map.entry("redstone", Cor.VERMELHO), Map.entry("orange", Cor.LARANJA),
				Map.entry("yellow", Cor.AMARELO), Map.entry("gold", Cor.AMARELO), Map.entry("green", Cor.VERDE), Map.entry("lime", Cor.VERDE),
				Map.entry("cyan", Cor.CIANO), Map.entry("blue", Cor.AZUL), Map.entry("purple", Cor.ROXO), Map.entry("pink", Cor.ROSA),
				Map.entry("brown", Cor.MARROM), Map.entry("gray", Cor.CINZA), Map.entry("black", Cor.PRETO), Map.entry("white", Cor.BRANCO));

		for (Block b : BuiltInRegistries.BLOCK) {
			String id = BuiltInRegistries.BLOCK.getKey(b).getPath();

			for (String parte : id.split("_")) {
				Cor cor = nomes.get(parte);
				h.assertTrue(cor == null || ClassificadorDeCores.doBloco(b.defaultBlockState(), h.getLevel(), BlockPos.ZERO).contains(cor), id + " deveria contar como " + cor);
			}
		}

		h.succeed();
	}

	/** Dá para ficar em cima de todo bloco da lista, e o ícone vale como resposta. */
	@GameTest
	public void blocosDaRoleta(GameTestHelper h) {
		java.util.Set<String> nomes = new java.util.HashSet<>();

		for (var b : com.nasuke.roletadocaos.jogo.BlocoSorteavel.TODOS) {
			var estado = b.icone().defaultBlockState();
			h.assertTrue(!estado.isAir() && !estado.getCollisionShape(h.getLevel(), BlockPos.ZERO).isEmpty(), b.pt() + " não dá para pisar");
			h.assertTrue(b.aceita().test(estado), b.pt() + " não aceita o próprio ícone");
			h.assertTrue(nomes.add(b.pt()), b.pt() + " está repetido");
		}

		h.succeed();
	}

	/** Todo item da Roleta de Crafting existe e tem receita de bancada. */
	@GameTest
	public void itensTemReceita(GameTestHelper h) {
		java.util.Set<net.minecraft.world.item.Item> fabricaveis = new java.util.HashSet<>();
		var contexto = net.minecraft.world.item.crafting.display.SlotDisplayContext.fromLevel(h.getLevel());

		for (var receita : h.getLevel().getServer().getRecipeManager().getRecipes()) {
			if (!(receita.value() instanceof net.minecraft.world.item.crafting.CraftingRecipe)) continue;
			for (var tela : receita.value().display()) fabricaveis.add(tela.result().resolveForFirstStack(contexto).getItem());
		}

		java.util.Set<String> nomes = new java.util.HashSet<>();

		for (var item : com.nasuke.roletadocaos.jogo.ItemSorteavel.TODOS) {
			h.assertTrue(item.icone() != net.minecraft.world.item.Items.AIR, item.pt() + " não existe");
			h.assertTrue(item.itens().contains(item.icone()), item.pt() + " não aceita o próprio ícone");
			h.assertTrue(item.itens().stream().anyMatch(fabricaveis::contains), item.pt() + " não tem receita");
			h.assertTrue(nomes.add(item.pt()), item.pt() + " está repetido");
		}

		h.succeed();
	}

	@GameTest
	public void sorteioUniforme(GameTestHelper h) {
		int[] vezes = new int[12];
		RandomSource sorte = RandomSource.create(42);
		for (int i = 0; i < 120_000; i++) vezes[RoletaDasCores.INSTANCIA.sortear(java.util.List.of(), sorte, -1).cor()]++;
		for (int i = 0; i < 12; i++) h.assertTrue(Math.abs(vezes[i] - 10_000) < 500, Cor.TODAS[i] + " saiu " + vezes[i] + " vezes");
		h.succeed();
	}
}
