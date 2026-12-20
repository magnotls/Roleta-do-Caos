package com.nasuke.roletadocaos.teste;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;

import com.nasuke.roletadocaos.cor.ClassificadorDeCores;
import com.nasuke.roletadocaos.cor.Cor;

/** Mostra todos os blocos de uma cor, para conferência a olho. */
class CatalogoScreen extends Screen {
	private final Cor cor;
	private final List<ItemStack> itens = new ArrayList<>();

	CatalogoScreen(Cor cor) {
		super(Component.literal("Catálogo"));
		this.cor = cor;
		Set<Item> vistos = new LinkedHashSet<>();

		for (Block b : BuiltInRegistries.BLOCK) {
			String nome = BuiltInRegistries.BLOCK.getKey(b).getPath();
			// Encerados e infestados são idênticos aos normais.
			if (nome.startsWith("waxed_") || nome.startsWith("infested_") || b.asItem() == Items.AIR) continue;
			if (ClassificadorDeCores.doBloco(b.defaultBlockState(), EmptyBlockGetter.INSTANCE, BlockPos.ZERO).contains(cor)) vistos.add(b.asItem());
		}

		vistos.forEach(i -> itens.add(new ItemStack(i)));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		g.fill(0, 0, width, height, 0xFF2B2735);
		g.fill(0, 0, width, 18, 0xFF000000 | cor.rgb);
		g.fill(4, 4, 8 + font.width(cor.pt + " / " + cor.en + "  (" + itens.size() + ")"), 15, 0xFF15121C);
		g.text(font, cor.pt + " / " + cor.en + "  (" + itens.size() + ")", 6, 6, 0xFFFFFFFF, false);
		int colunas = (width - 8) / 19;
		for (int i = 0; i < itens.size(); i++) g.fakeItem(itens.get(i), 5 + i % colunas * 19, 22 + i / colunas * 19);
	}
}
