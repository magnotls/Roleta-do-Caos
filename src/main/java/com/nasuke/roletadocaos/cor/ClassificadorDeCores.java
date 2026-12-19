package com.nasuke.roletadocaos.cor;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

import com.nasuke.roletadocaos.Config;

/**
 * Diz de que cor um bloco parece ser.
 *
 * <p>Usa a cor que o próprio Minecraft dá ao bloco nos mapas, e não o nome dele. Assim a
 * terracota ciano, que na tela é cinza, conta como cinza, e blocos novos já funcionam.
 * A primeira cor é a principal; as outras existem para tons que ficam no meio do caminho.
 */
public final class ClassificadorDeCores {
	private static final Map<MapColor, Set<Cor>> TABELA = new HashMap<>();

	/** Blocos em que a cor do mapa não bate com o que se vê. Chave: pedaço do id do bloco. */
	private static final Map<String, Set<Cor>> EXCECOES = Map.ofEntries(
			Map.entry("tuff", Set.of(Cor.CINZA)),
			Map.entry("basalt", Set.of(Cor.CINZA)),
			Map.entry("anvil", Set.of(Cor.CINZA)),
			Map.entry("grindstone", Set.of(Cor.CINZA)),
			Map.entry("lodestone", Set.of(Cor.CINZA)),
			Map.entry("heavy_core", Set.of(Cor.CINZA)),
			Map.entry("calcite", Set.of(Cor.BRANCO)),
			Map.entry("bone_block", Set.of(Cor.BRANCO)),
			Map.entry("shroomlight", Set.of(Cor.LARANJA)),
			Map.entry("magma_block", Set.of(Cor.LARANJA, Cor.VERMELHO)),
			Map.entry("ancient_debris", Set.of(Cor.MARROM)),
			Map.entry("crying_obsidian", Set.of(Cor.ROXO, Cor.PRETO)),
			Map.entry("ender_chest", Set.of(Cor.PRETO)),
			Map.entry("warped_hyphae", Set.of(Cor.CIANO)));
	private static final Map<Block, Optional<Set<Cor>>> CACHE = new ConcurrentHashMap<>();

	private ClassificadorDeCores() {
	}

	private static void cor(Cor principal, MapColor... tons) {
		for (MapColor tom : tons) TABELA.put(tom, Set.of(principal));
	}

	private static void duas(Cor a, Cor b, MapColor... tons) {
		for (MapColor tom : tons) TABELA.put(tom, Set.of(a, b));
	}

	static {
		cor(Cor.VERMELHO, MapColor.FIRE, MapColor.COLOR_RED, MapColor.NETHER, MapColor.TERRACOTTA_RED,
				MapColor.CRIMSON_NYLIUM, MapColor.CRIMSON_HYPHAE);
		cor(Cor.LARANJA, MapColor.COLOR_ORANGE, MapColor.TERRACOTTA_ORANGE);
		cor(Cor.AMARELO, MapColor.SAND, MapColor.COLOR_YELLOW, MapColor.GOLD);
		duas(Cor.AMARELO, Cor.LARANJA, MapColor.TERRACOTTA_YELLOW);
		cor(Cor.VERDE, MapColor.GRASS, MapColor.PLANT, MapColor.COLOR_LIGHT_GREEN, MapColor.COLOR_GREEN,
				MapColor.EMERALD, MapColor.TERRACOTTA_LIGHT_GREEN, MapColor.TERRACOTTA_GREEN, MapColor.GLOW_LICHEN);
		cor(Cor.CIANO, MapColor.COLOR_CYAN, MapColor.DIAMOND, MapColor.WARPED_NYLIUM, MapColor.WARPED_STEM,
				MapColor.WARPED_WART_BLOCK);
		cor(Cor.AZUL, MapColor.COLOR_BLUE, MapColor.COLOR_LIGHT_BLUE, MapColor.LAPIS, MapColor.WATER, MapColor.ICE);
		cor(Cor.ROXO, MapColor.COLOR_PURPLE, MapColor.TERRACOTTA_BLUE, MapColor.WARPED_HYPHAE);
		duas(Cor.ROXO, Cor.AZUL, MapColor.TERRACOTTA_LIGHT_BLUE);
		duas(Cor.ROXO, Cor.ROSA, MapColor.COLOR_MAGENTA, MapColor.TERRACOTTA_PURPLE, MapColor.TERRACOTTA_MAGENTA,
				MapColor.CRIMSON_STEM);
		cor(Cor.ROSA, MapColor.COLOR_PINK);
		duas(Cor.ROSA, Cor.VERMELHO, MapColor.TERRACOTTA_PINK);
		duas(Cor.ROSA, Cor.BRANCO, MapColor.TERRACOTTA_WHITE);
		cor(Cor.MARROM, MapColor.DIRT, MapColor.WOOD, MapColor.COLOR_BROWN, MapColor.PODZOL,
				MapColor.TERRACOTTA_BROWN, MapColor.TERRACOTTA_GRAY, MapColor.TERRACOTTA_LIGHT_GRAY, MapColor.RAW_IRON);
		cor(Cor.CINZA, MapColor.STONE, MapColor.COLOR_GRAY, MapColor.COLOR_LIGHT_GRAY, MapColor.CLAY,
				MapColor.DEEPSLATE, MapColor.TERRACOTTA_CYAN);
		cor(Cor.PRETO, MapColor.COLOR_BLACK, MapColor.TERRACOTTA_BLACK);
		cor(Cor.BRANCO, MapColor.SNOW, MapColor.WOOL, MapColor.QUARTZ, MapColor.METAL);
	}

	/** Cores de um bloco; vazio para blocos sem cor própria, como vidro comum e ar. */
	public static Set<Cor> doBloco(BlockState estado, BlockGetter mundo, BlockPos pos) {
		if (estado.isAir()) return Set.of();
		Optional<Set<Cor>> excecao = CACHE.computeIfAbsent(estado.getBlock(), ClassificadorDeCores::excecao);
		return excecao.isPresent() ? excecao.get() : TABELA.getOrDefault(estado.getMapColor(mundo, pos), Set.of());
	}

	private static Optional<Set<Cor>> excecao(Block bloco) {
		Identifier id = BuiltInRegistries.BLOCK.getKey(bloco);
		if (!id.getNamespace().equals("minecraft")) return Optional.empty();
		return EXCECOES.entrySet().stream().filter(e -> id.getPath().contains(e.getKey())).map(Map.Entry::getValue).findFirst();
	}

	/** Cores em que o jogador está pisando agora. */
	public static Set<Cor> sobOsPes(ServerPlayer jogador) {
		Set<Cor> cores = EnumSet.noneOf(Cor.class);

		if (Config.get().liquidos_contam) {
			if (jogador.isInWater()) cores.add(Cor.AZUL);
			if (jogador.isInLava()) cores.add(Cor.LARANJA);
		}

		if (!jogador.onGround()) return cores;

		// Neve fina não tem colisão: o jogador pisa no bloco de baixo, mas o que se vê é branco.
		if (jogador.level().getBlockState(jogador.blockPosition()).is(Blocks.SNOW)) {
			cores.add(Cor.BRANCO);
			return cores;
		}

		BlockPos pos = jogador.getOnPos();
		cores.addAll(doBloco(jogador.level().getBlockState(pos), jogador.level(), pos));
		return cores;
	}
}
