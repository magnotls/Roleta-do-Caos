package com.nasuke.roletadocaos.jogo;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Um bloco que pode sair na Roleta dos Blocos. Para aumentar a roleta, basta acrescentar linhas em {@link #TODOS}.
 *
 * @param icone  bloco mostrado na roleta
 * @param aceita quais blocos do mundo valem; "tronco", por exemplo, aceita o de qualquer árvore
 */
public record BlocoSorteavel(String pt, String en, Nivel nivel, Block icone, Predicate<BlockState> aceita) implements Sorteavel {
	public static final List<BlocoSorteavel> TODOS = new ArrayList<>();

	private static void um(Nivel nivel, String pt, String en, Block... blocos) {
		List<Block> aceitos = List.of(blocos);
		TODOS.add(new BlocoSorteavel(pt, en, nivel, blocos[0], estado -> aceitos.contains(estado.getBlock())));
	}

	private static void familia(Nivel nivel, String pt, String en, Block icone, TagKey<Block> familia) {
		TODOS.add(new BlocoSorteavel(pt, en, nivel, icone, estado -> estado.is(familia)));
	}

	static {
		um(Nivel.FACIL, "TERRA", "DIRT", Blocks.DIRT);
		um(Nivel.FACIL, "GRAMA", "GRASS BLOCK", Blocks.GRASS_BLOCK);
		um(Nivel.FACIL, "AREIA", "SAND", Blocks.SAND);
		um(Nivel.FACIL, "PEDRA", "STONE", Blocks.STONE);
		familia(Nivel.FACIL, "TRONCO", "LOG", Blocks.OAK_LOG, BlockTags.LOGS);
		familia(Nivel.FACIL, "FOLHAS", "LEAVES", Blocks.OAK_LEAVES, BlockTags.LEAVES);
		familia(Nivel.FACIL, "TÁBUAS", "PLANKS", Blocks.OAK_PLANKS, BlockTags.PLANKS);
		familia(Nivel.FACIL, "LAJE DE MADEIRA", "WOODEN SLAB", Blocks.OAK_SLAB, BlockTags.WOODEN_SLABS);
		um(Nivel.FACIL, "BANCADA", "CRAFTING TABLE", Blocks.CRAFTING_TABLE);

		um(Nivel.MEDIO, "CASCALHO", "GRAVEL", Blocks.GRAVEL);
		um(Nivel.MEDIO, "ARGILA", "CLAY", Blocks.CLAY);
		um(Nivel.MEDIO, "PEDREGULHO", "COBBLESTONE", Blocks.COBBLESTONE);
		um(Nivel.MEDIO, "FORNALHA", "FURNACE", Blocks.FURNACE);
		um(Nivel.MEDIO, "BAÚ", "CHEST", Blocks.CHEST);
		um(Nivel.MEDIO, "DIORITO", "DIORITE", Blocks.DIORITE);
		um(Nivel.MEDIO, "ANDESITO", "ANDESITE", Blocks.ANDESITE);
		um(Nivel.MEDIO, "GRANITO", "GRANITE", Blocks.GRANITE);
		um(Nivel.MEDIO, "MINÉRIO DE CARVÃO", "COAL ORE", Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE);
		um(Nivel.MEDIO, "MINÉRIO DE COBRE", "COPPER ORE", Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE);
		um(Nivel.MEDIO, "MINÉRIO DE FERRO", "IRON ORE", Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE);
		familia(Nivel.MEDIO, "LÃ", "WOOL", BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace("white_wool")), BlockTags.WOOL);
		um(Nivel.MEDIO, "VIDRO", "GLASS", Blocks.GLASS);

		um(Nivel.DIFICIL, "ABÓBORA", "PUMPKIN", Blocks.PUMPKIN, Blocks.CARVED_PUMPKIN);
		um(Nivel.DIFICIL, "OBSIDIANA", "OBSIDIAN", Blocks.OBSIDIAN);
		um(Nivel.DIFICIL, "ARDÓSIA", "DEEPSLATE", Blocks.DEEPSLATE);
		um(Nivel.DIFICIL, "TIJOLOS", "BRICKS", Blocks.BRICKS);
		um(Nivel.DIFICIL, "TIJOLOS DE PEDRA", "STONE BRICKS", Blocks.STONE_BRICKS);
		um(Nivel.DIFICIL, "FARDO DE FENO", "HAY BALE", Blocks.HAY_BLOCK);
		um(Nivel.DIFICIL, "MINÉRIO DE OURO", "GOLD ORE", Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE);
		um(Nivel.DIFICIL, "MINÉRIO DE REDSTONE", "REDSTONE ORE", Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE);
		um(Nivel.DIFICIL, "MINÉRIO DE LÁPIS", "LAPIS ORE", Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE);
		um(Nivel.DIFICIL, "MINÉRIO DE DIAMANTE", "DIAMOND ORE", Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE);
		um(Nivel.DIFICIL, "BLOCO DE CARVÃO", "COAL BLOCK", Blocks.COAL_BLOCK);
		um(Nivel.DIFICIL, "BLOCO DE FERRO BRUTO", "RAW IRON BLOCK", Blocks.RAW_IRON_BLOCK);
		um(Nivel.DIFICIL, "BLOCO DE FERRO", "IRON BLOCK", Blocks.IRON_BLOCK);
	}

	public static int indice(String pt) {
		for (int i = 0; i < TODOS.size(); i++) {
			if (TODOS.get(i).pt.equals(pt)) return i;
		}

		throw new IllegalArgumentException(pt);
	}
}
