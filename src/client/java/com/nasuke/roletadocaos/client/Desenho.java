package com.nasuke.roletadocaos.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

import com.nasuke.roletadocaos.RoletaDoCaos;

/** Peças de desenho e curvas de animação usadas pela roleta e pelo menu. */
final class Desenho {
	static final int FUNDO = 0xE6161320;
	static final int BORDA = 0xFF4F3D6B;
	static final int OURO = 0xFFFFCC33;

	private Desenho() {
	}

	static Identifier textura(String nome) {
		return RoletaDoCaos.id("textures/gui/roleta/" + nome + ".png");
	}

	/** Textura quadrada de {@code lado} pontos, centrada na origem da pose atual. */
	static void quadro(GuiGraphicsExtractor g, Identifier textura, float lado, float graus, int cor) {
		g.pose().pushMatrix();
		g.pose().rotate((float) Math.toRadians(graus));
		g.pose().scale(lado / 512f);
		g.blit(RenderPipelines.GUI_TEXTURED, textura, -256, -256, 0, 0, 512, 512, 512, 512, 512, 512, cor);
		g.pose().popMatrix();
	}

	/** Texto centrado em (x, y = topo), reduzido se não couber em {@code larguraMax}. */
	static void texto(GuiGraphicsExtractor g, String texto, float x, float y, float escala, int cor, float larguraMax) {
		if ((cor >>> 24) < 8) return; // Alfa quase zero: nada para mostrar.
		Font fonte = Minecraft.getInstance().font;
		int largura = fonte.width(texto);
		float e = Math.min(escala, larguraMax / Math.max(1, largura));
		g.pose().pushMatrix();
		g.pose().translate(x, y + (escala - e) * 4);
		g.pose().scale(e);
		g.text(fonte, texto, -largura / 2, 0, cor, true);
		g.pose().popMatrix();
	}

	/** Texto com contorno escuro, legível sobre céu, neve ou grama sem precisar de fundo. */
	static void contornado(GuiGraphicsExtractor g, String texto, float x, float y, float escala, int cor, float larguraMax) {
		int alfa = cor >>> 24;
		if (alfa < 8) return;
		Font fonte = Minecraft.getInstance().font;
		int largura = fonte.width(texto);
		float e = Math.min(escala, larguraMax / Math.max(1, largura));
		int escuro = alfa << 24 | 0x0E0B14;
		g.pose().pushMatrix();
		g.pose().translate(x, y + (escala - e) * 4);
		g.pose().scale(e);

		for (int dx = -1; dx <= 1; dx++) {
			for (int dy = -1; dy <= 1; dy++) {
				if (dx != 0 || dy != 0) g.text(fonte, texto, -largura / 2 + dx, dy, escuro, false);
			}
		}

		g.text(fonte, texto, -largura / 2, 0, cor, false);
		g.pose().popMatrix();
	}

	static void painel(GuiGraphicsExtractor g, int x, int y, int l, int a, int borda) {
		g.fill(x + 1, y, x + l - 1, y + a, 0xFF0B0910);
		g.fill(x, y + 1, x + l, y + a - 1, 0xFF0B0910);
		g.fill(x + 1, y + 1, x + l - 1, y + a - 1, borda);
		g.fill(x + 2, y + 2, x + l - 2, y + a - 2, 0xFF161320);
	}

	static int alfa(int rgb, float a) {
		return Mth.clamp((int) (a * 255), 0, 255) << 24 | rgb & 0xFFFFFF;
	}

	static int misturar(int a, int b, float t) {
		int r = (int) Mth.lerp(t, a >> 16 & 255, b >> 16 & 255);
		int v = (int) Mth.lerp(t, a >> 8 & 255, b >> 8 & 255);
		int z = (int) Mth.lerp(t, a & 255, b & 255);
		return 0xFF000000 | r << 16 | v << 8 | z;
	}

	/** Cresce, passa um pouco do ponto e volta: o efeito Pop. */
	static float pop(float t) {
		t = Mth.clamp(t, 0, 1) - 1;
		return 1 + 2.7f * t * t * t + 1.7f * t * t;
	}

	static float suave(float t) {
		t = Mth.clamp(t, 0, 1);
		return t * t * (3 - 2 * t);
	}
}
