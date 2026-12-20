package com.nasuke.roletadocaos.jogo;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Um item que pode sair na Roleta de Crafting. Para aumentar a roleta, basta acrescentar linhas em {@link #TODOS}.
 *
 * @param familia quando não é nula, vale qualquer item do grupo: "tábuas" aceita as de toda madeira
 */
public record ItemSorteavel(String pt, String en, Nivel nivel, Item icone, TagKey<Item> familia) implements Sorteavel {
	public static final List<ItemSorteavel> TODOS = new ArrayList<>();

	private static Item item(String id) {
		return BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(id));
	}

	private static void um(Nivel nivel, String pt, String en, String id) {
		TODOS.add(new ItemSorteavel(pt, en, nivel, item(id), null));
	}

	private static void familia(Nivel nivel, String pt, String en, String icone, TagKey<Item> familia) {
		TODOS.add(new ItemSorteavel(pt, en, nivel, item(icone), familia));
	}

	static {
		familia(Nivel.FACIL, "TÁBUAS", "PLANKS", "oak_planks", ItemTags.PLANKS);
		um(Nivel.FACIL, "GRAVETOS", "STICKS", "stick");
		um(Nivel.FACIL, "BANCADA", "CRAFTING TABLE", "crafting_table");
		um(Nivel.FACIL, "ESPADA DE MADEIRA", "WOODEN SWORD", "wooden_sword");
		um(Nivel.FACIL, "PICARETA DE MADEIRA", "WOODEN PICKAXE", "wooden_pickaxe");
		um(Nivel.FACIL, "MACHADO DE MADEIRA", "WOODEN AXE", "wooden_axe");
		um(Nivel.FACIL, "PÁ DE MADEIRA", "WOODEN SHOVEL", "wooden_shovel");
		um(Nivel.FACIL, "ENXADA DE MADEIRA", "WOODEN HOE", "wooden_hoe");
		um(Nivel.FACIL, "TIGELA", "BOWL", "bowl");
		um(Nivel.FACIL, "BAÚ", "CHEST", "chest");
		um(Nivel.FACIL, "BARRIL", "BARREL", "barrel");
		familia(Nivel.FACIL, "LAJE DE MADEIRA", "WOODEN SLAB", "oak_slab", ItemTags.WOODEN_SLABS);
		familia(Nivel.FACIL, "ESCADARIA DE MADEIRA", "WOODEN STAIRS", "oak_stairs", ItemTags.WOODEN_STAIRS);
		familia(Nivel.FACIL, "PORTA DE MADEIRA", "WOODEN DOOR", "oak_door", ItemTags.WOODEN_DOORS);
		familia(Nivel.FACIL, "ALÇAPÃO", "TRAPDOOR", "oak_trapdoor", ItemTags.WOODEN_TRAPDOORS);
		familia(Nivel.FACIL, "CERCA", "FENCE", "oak_fence", ItemTags.WOODEN_FENCES);
		familia(Nivel.FACIL, "BOTÃO DE MADEIRA", "WOODEN BUTTON", "oak_button", ItemTags.WOODEN_BUTTONS);
		familia(Nivel.FACIL, "PLACA DE PRESSÃO", "PRESSURE PLATE", "oak_pressure_plate", ItemTags.WOODEN_PRESSURE_PLATES);
		familia(Nivel.FACIL, "PLACA", "SIGN", "oak_sign", ItemTags.SIGNS);
		familia(Nivel.FACIL, "BARCO", "BOAT", "oak_boat", ItemTags.BOATS);

		um(Nivel.MEDIO, "ESPADA DE PEDRA", "STONE SWORD", "stone_sword");
		um(Nivel.MEDIO, "PICARETA DE PEDRA", "STONE PICKAXE", "stone_pickaxe");
		um(Nivel.MEDIO, "MACHADO DE PEDRA", "STONE AXE", "stone_axe");
		um(Nivel.MEDIO, "FORNALHA", "FURNACE", "furnace");
		um(Nivel.MEDIO, "DEFUMADOR", "SMOKER", "smoker");
		um(Nivel.MEDIO, "TOCHA", "TORCH", "torch");
		um(Nivel.MEDIO, "FOGUEIRA", "CAMPFIRE", "campfire");
		um(Nivel.MEDIO, "ESCADA DE MÃO", "LADDER", "ladder");
		um(Nivel.MEDIO, "TIJOLOS DE PEDRA", "STONE BRICKS", "stone_bricks");
		um(Nivel.MEDIO, "CORTADOR DE PEDRA", "STONECUTTER", "stonecutter");
		um(Nivel.MEDIO, "ESCUDO", "SHIELD", "shield");
		um(Nivel.MEDIO, "BALDE", "BUCKET", "bucket");
		um(Nivel.MEDIO, "TESOURA", "SHEARS", "shears");
		um(Nivel.MEDIO, "PICARETA DE FERRO", "IRON PICKAXE", "iron_pickaxe");
		um(Nivel.MEDIO, "ESPADA DE FERRO", "IRON SWORD", "iron_sword");
		familia(Nivel.MEDIO, "CAMA", "BED", "red_bed", ItemTags.BEDS);

		um(Nivel.DIFICIL, "BLOCO DE FERRO BRUTO", "RAW IRON BLOCK", "raw_iron_block");
		um(Nivel.DIFICIL, "BLOCO DE FERRO", "IRON BLOCK", "iron_block");
		um(Nivel.DIFICIL, "BLOCO DE COBRE", "COPPER BLOCK", "copper_block");
		um(Nivel.DIFICIL, "BLOCO DE CARVÃO", "COAL BLOCK", "coal_block");
		um(Nivel.DIFICIL, "CAPACETE DE FERRO", "IRON HELMET", "iron_helmet");
		um(Nivel.DIFICIL, "PEITORAL DE FERRO", "IRON CHESTPLATE", "iron_chestplate");
		um(Nivel.DIFICIL, "CALÇA DE FERRO", "IRON LEGGINGS", "iron_leggings");
		um(Nivel.DIFICIL, "ALTO-FORNO", "BLAST FURNACE", "blast_furnace");
		um(Nivel.DIFICIL, "FUNIL", "HOPPER", "hopper");
		um(Nivel.DIFICIL, "CARRINHO", "MINECART", "minecart");
		um(Nivel.DIFICIL, "TRILHOS", "RAILS", "rail");
		um(Nivel.DIFICIL, "PISTÃO", "PISTON", "piston");
		um(Nivel.DIFICIL, "BÚSSOLA", "COMPASS", "compass");
		um(Nivel.DIFICIL, "ISQUEIRO", "FLINT AND STEEL", "flint_and_steel");
		um(Nivel.DIFICIL, "ESPADA DE OURO", "GOLDEN SWORD", "golden_sword");
		um(Nivel.DIFICIL, "BOLO", "CAKE", "cake");
		um(Nivel.DIFICIL, "PICARETA DE DIAMANTE", "DIAMOND PICKAXE", "diamond_pickaxe");
	}

	public boolean aceita(ItemStack pilha) {
		return familia == null ? pilha.is(icone) : pilha.is(familia);
	}

	/** Todos os itens que contam como resposta. */
	public List<Item> itens() {
		return familia == null ? List.of(icone) : BuiltInRegistries.ITEM.stream().filter(i -> new ItemStack(i).is(familia)).toList();
	}

	public static int indice(String pt) {
		for (int i = 0; i < TODOS.size(); i++) {
			if (TODOS.get(i).pt.equals(pt)) return i;
		}

		throw new IllegalArgumentException(pt);
	}
}
