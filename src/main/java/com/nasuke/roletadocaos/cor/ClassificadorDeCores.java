package com.nasuke.roletadocaos.cor;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.MapColor;

import com.nasuke.roletadocaos.Config;

/**
 * Diz de que cores um bloco é.
 *
 * <p>A resposta vem de {@code cores_dos_blocos.json}, feito a partir da textura de cada bloco do jogo.
 * Um bloco pode ter mais de uma cor: o minério de redstone é cinza e vermelho. Blocos que não estão
 * na lista (de outros mods) usam a cor que têm no mapa.
 */
public final class ClassificadorDeCores {
	private static final Map<Block, Set<Cor>> TABELA = new HashMap<>();
	private static final Map<MapColor, Cor> PELO_MAPA = new HashMap<>();
	private static final Set<Cor> NEVADO = Set.of(Cor.BRANCO);

	private ClassificadorDeCores() {
	}

	private static void mapa(Cor cor, MapColor... tons) {
		for (MapColor tom : tons) PELO_MAPA.put(tom, cor);
	}

	static {
		mapa(Cor.VERMELHO, MapColor.FIRE, MapColor.COLOR_RED, MapColor.NETHER, MapColor.TERRACOTTA_RED, MapColor.CRIMSON_NYLIUM,
				MapColor.CRIMSON_HYPHAE);
		mapa(Cor.LARANJA, MapColor.COLOR_ORANGE, MapColor.TERRACOTTA_ORANGE);
		mapa(Cor.AMARELO, MapColor.SAND, MapColor.COLOR_YELLOW, MapColor.GOLD, MapColor.TERRACOTTA_YELLOW);
		mapa(Cor.VERDE, MapColor.GRASS, MapColor.PLANT, MapColor.COLOR_LIGHT_GREEN, MapColor.COLOR_GREEN, MapColor.EMERALD,
				MapColor.TERRACOTTA_LIGHT_GREEN, MapColor.TERRACOTTA_GREEN, MapColor.GLOW_LICHEN);
		mapa(Cor.CIANO, MapColor.COLOR_CYAN, MapColor.DIAMOND, MapColor.WARPED_NYLIUM, MapColor.WARPED_STEM, MapColor.WARPED_HYPHAE,
				MapColor.WARPED_WART_BLOCK);
		mapa(Cor.AZUL, MapColor.COLOR_BLUE, MapColor.COLOR_LIGHT_BLUE, MapColor.LAPIS, MapColor.WATER, MapColor.ICE);
		mapa(Cor.ROXO, MapColor.COLOR_PURPLE, MapColor.TERRACOTTA_BLUE, MapColor.TERRACOTTA_LIGHT_BLUE, MapColor.CRIMSON_STEM);
		mapa(Cor.ROSA, MapColor.COLOR_PINK, MapColor.COLOR_MAGENTA, MapColor.TERRACOTTA_PINK, MapColor.TERRACOTTA_PURPLE,
				MapColor.TERRACOTTA_MAGENTA);
		mapa(Cor.MARROM, MapColor.DIRT, MapColor.WOOD, MapColor.COLOR_BROWN, MapColor.PODZOL, MapColor.TERRACOTTA_BROWN,
				MapColor.TERRACOTTA_GRAY, MapColor.TERRACOTTA_LIGHT_GRAY, MapColor.RAW_IRON);
		mapa(Cor.CINZA, MapColor.STONE, MapColor.COLOR_GRAY, MapColor.COLOR_LIGHT_GRAY, MapColor.CLAY, MapColor.TERRACOTTA_CYAN);
		mapa(Cor.PRETO, MapColor.COLOR_BLACK, MapColor.TERRACOTTA_BLACK, MapColor.DEEPSLATE);
		mapa(Cor.BRANCO, MapColor.SNOW, MapColor.WOOL, MapColor.QUARTZ, MapColor.METAL, MapColor.TERRACOTTA_WHITE);
		carregar();
	}

	private static void carregar() {
		try (InputStream arquivo = ClassificadorDeCores.class.getResourceAsStream("/roletadocaos/cores_dos_blocos.json")) {
			if (arquivo == null) throw new IOException("cores_dos_blocos.json não está no mod");
			JsonObject json = JsonParser.parseReader(new InputStreamReader(arquivo, StandardCharsets.UTF_8)).getAsJsonObject();

			for (Map.Entry<String, JsonElement> lista : json.entrySet()) {
				for (JsonElement nome : lista.getValue().getAsJsonArray()) {
					BuiltInRegistries.BLOCK.getOptional(Identifier.withDefaultNamespace(nome.getAsString())).ifPresent(bloco -> {
						Set<Cor> cores = TABELA.computeIfAbsent(bloco, b -> EnumSet.noneOf(Cor.class));
						if (!lista.getKey().equals("SEM_COR")) cores.add(Cor.valueOf(lista.getKey()));
					});
				}
			}

			TABELA.replaceAll((bloco, cores) -> Collections.unmodifiableSet(cores));
		} catch (IOException e) {
			throw new IllegalStateException("Não deu para ler a tabela de cores", e);
		}
	}

	public static boolean naTabela(Block bloco) {
		return TABELA.containsKey(bloco);
	}

	/** Cores de um bloco; vazio para o que não tem cor própria, como vidro comum e ar. */
	public static Set<Cor> doBloco(BlockState estado, BlockGetter mundo, BlockPos pos) {
		// Grama com neve em cima mostra o topo branco.
		if (estado.hasProperty(BlockStateProperties.SNOWY) && estado.getValue(BlockStateProperties.SNOWY)) return NEVADO;
		Set<Cor> cores = TABELA.get(estado.getBlock());
		if (cores != null) return cores;
		Cor doMapa = PELO_MAPA.get(estado.getMapColor(mundo, pos));
		return doMapa == null ? Set.of() : Set.of(doMapa);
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
