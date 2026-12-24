package com.nasuke.roletadocaos.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Menu das roletas (tecla R). */
public class MenuScreen extends Screen {
	private int topoDosCartoes = 44;

	public MenuScreen() {
		super(Component.literal("Roleta do Caos"));
	}

	@Override
	protected void init() {
		int l = Math.min(150, (width - 24) / 2);
		// Cabe tudo na tela: título, 5 cartões em 3 linhas e o PARAR embaixo.
		int a = Math.max(40, Math.min(58, (height - 44 - 36 - 16) / 3));
		int x = width / 2 - l - 4;
		int y = Math.max(44, (height - (3 * a + 16 + 6 + 22)) / 2 + 10);
		topoDosCartoes = y;
		addRenderableWidget(new Cartao(x, y, l, a, "CORES", "COLORS", "Ache a cor e pise nela", null, "roleta cores"));
		addRenderableWidget(new Cartao(x + l + 8, y, l, a, "MORTE", "DEATH", "Não toque na cor", Items.WITHER_SKELETON_SKULL, "roleta morte"));
		addRenderableWidget(new Cartao(x, y + a + 8, l, a, "BLOCOS", "BLOCKS", "Ache o bloco e pise nele", Items.GRASS_BLOCK, "roleta blocos"));
		addRenderableWidget(new Cartao(x + l + 8, y + a + 8, l, a, "FABRICAR", "CRAFTING", "Fabrique o item a tempo", Items.CRAFTING_TABLE, "roleta crafting"));
		addRenderableWidget(new Cartao(width / 2 - l / 2, y + 2 * (a + 8), l, a, "TROLL", "TROLL COLOR", "Adivinhe a cor da palavra", Items.NAME_TAG, "roleta troll"));
		addRenderableWidget(new Cartao(width / 2 - 70, y + 3 * a + 22, 140, 22, "PARAR / STOP", null, null, null, "roleta stop"));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		super.extractRenderState(g, mouseX, mouseY, delta);
		Desenho.texto(g, "ROLETA DO CAOS", width / 2f, topoDosCartoes - 38, 2.2f, Desenho.OURO, width - 12);
		Desenho.texto(g, "WHEEL OF CHAOS", width / 2f, topoDosCartoes - 17, 1, 0xFFD8D0E6, width - 12);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private static final class Cartao extends AbstractWidget {
		private final String pt;
		private final String en;
		private final String descricao;
		private final ItemStack icone;
		private final String comando;
		private float cresce;
		private long antes = Util.getMillis();
		private boolean estavaEmCima;

		Cartao(int x, int y, int l, int a, String pt, String en, String descricao, Item icone, String comando) {
			super(x, y, l, a, Component.literal(en == null ? pt : pt + " / " + en));
			this.pt = pt;
			this.en = en;
			this.descricao = descricao;
			this.icone = icone == null ? null : new ItemStack(icone);
			this.comando = comando;
			this.active = comando != null;
		}

		@Override
		protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
			boolean emCima = active && isHoveredOrFocused();
			if (emCima && !estavaEmCima) Sons.PASSAR.tocar();
			estavaEmCima = emCima;

			// Aproximação suave do tamanho, independente da taxa de quadros.
			long agora = Util.getMillis();
			float passo = 1 - (float) Math.exp(-(agora - antes) / 55.0);
			antes = agora;
			cresce += ((emCima ? 1 : 0) - cresce) * passo;

			g.pose().pushMatrix();
			g.pose().translate(getX() + width / 2f, getY() + height / 2f);
			g.pose().scale(1 + 0.06f * cresce);
			int x = -width / 2;
			int y = -height / 2;
			Desenho.painel(g, x, y, width, height, active ? Desenho.misturar(Desenho.BORDA, Desenho.OURO, cresce) : 0xFF2C2638);

			if (en == null) {
				Desenho.texto(g, pt, 0, -4, 1, 0xFFFF7070, width - 10);
			} else {
				g.pose().pushMatrix();
				g.pose().translate(x + 27, 0);

				if (icone == null) {
					Desenho.quadro(g, Desenho.textura("disco"), 42, cresce * 60, 0xFFFFFFFF);
					Desenho.quadro(g, Desenho.textura("aro_0"), 42, 0, 0xFFFFFFFF);
					Desenho.quadro(g, Desenho.textura("centro"), 42, 0, 0xFFFFFFFF);
				} else {
					g.pose().scale(2);
					g.fakeItem(icone, -8, -8);
				}

				g.pose().popMatrix();
				float meio = x + 50 + (width - 56) / 2f;
				int espaco = width - 58;
				Desenho.texto(g, pt, meio, y + 9 + (height - 58) / 2, 1.5f, active ? 0xFFFFFFFF : 0xFF8D8699, espaco);
				Desenho.texto(g, en, meio, y + 24 + (height - 58) / 2, 1, active ? Desenho.OURO : 0xFF6F687C, espaco);
				Desenho.texto(g, active ? descricao : "Em breve / Coming soon", meio, y + 39 + (height - 58) / 2, 0.8f, active ? 0xFFB7AECB : 0xFF6F687C, espaco);
			}

			g.pose().popMatrix();
		}

		@Override
		public void onClick(MouseButtonEvent evento, boolean duplo) {
			Minecraft cliente = Minecraft.getInstance();
			if (comando == null || cliente.player == null) return;
			cliente.player.connection.sendCommand(comando);
			cliente.gui.setScreen(null);
		}

		@Override
		public void playDownSound(SoundManager sons) {
			Sons.CLICAR.tocar();
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput saida) {
			defaultButtonNarrationText(saida);
		}
	}
}
