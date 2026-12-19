package com.nasuke.roletadocaos.teste;

import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import com.nasuke.roletadocaos.Config;
import com.nasuke.roletadocaos.client.MenuScreen;
import com.nasuke.roletadocaos.cor.Cor;
import com.nasuke.roletadocaos.jogo.Fase;
import com.nasuke.roletadocaos.jogo.Gerenciador;
import com.nasuke.roletadocaos.jogo.Situacao;

/** Joga uma partida de verdade: ganha uma rodada, perde outra e para no meio da terceira. */
@SuppressWarnings("UnstableApiUsage")
public class RoletaClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext c) {
		c.getInput().resizeWindow(1280, 720);
		c.runOnClient(cliente -> {
			cliente.options.guiScale().set(3);
			cliente.options.renderDistance().set(4);
		});
		Config.get().cores_desafio_segundos = 12;

		try (TestSingleplayerContext mundo = c.worldBuilder().create()) {
			var servidor = mundo.getServer();
			passo("mundo criado");
			servidor.runCommand("gamemode survival @a");
			servidor.runCommand("time set day");
			mundo.getConnection().waitForChunksRender();

			passo("mundo desenhado");
			c.setScreen(MenuScreen::new);
			c.waitTicks(5);
			c.takeScreenshot("menu");
			c.setScreen(() -> null);

			// Rodada 1: pisa na cor e vence
			servidor.runCommand("roleta cores");
			servidor.runOnServer(s -> Gerenciador.forcarProximo(Cor.VERMELHO.ordinal()));
			fase(servidor, Fase.GIRO);
			c.waitTicks(30);
			c.takeScreenshot("giro");
			c.waitTicks(70);
			c.takeScreenshot("giro_fim");
			fase(servidor, Fase.REVELACAO);
			c.waitTicks(25);
			c.takeScreenshot("revelacao");
			fase(servidor, Fase.DESAFIO);
			c.waitTicks(40);
			c.takeScreenshot("desafio");
			exigir(servidor.computeOnServer(s -> Gerenciador.situacao(jogador(s)) == Situacao.JOGANDO), "venceu sem pisar na cor");
			servidor.runOnServer(s -> {
				BlockPos pos = jogador(s).blockPosition().below();
				jogador(s).level().setBlockAndUpdate(pos, Blocks.REDSTONE_BLOCK.defaultBlockState());
			});
			servidor.waitFor(s -> Gerenciador.situacao(jogador(s)) == Situacao.VENCEU, 40);
			c.waitTicks(14);
			c.takeScreenshot("vitoria");
			fase(servidor, Fase.INTERVALO);

			// Rodada 2 (tela vertical): não acha a cor e morre
			c.getInput().resizeWindow(608, 1080);
			servidor.runOnServer(s -> Gerenciador.forcarProximo(Cor.ROSA.ordinal()));
			fase(servidor, Fase.GIRO);
			c.waitTicks(50);
			c.takeScreenshot("vertical_giro");
			fase(servidor, Fase.REVELACAO);
			c.waitTicks(25);
			c.takeScreenshot("vertical_revelacao");
			fase(servidor, Fase.DESAFIO);
			c.waitTicks(12 * 20 - 55);
			c.takeScreenshot("vertical_urgente");
			fase(servidor, Fase.CASTIGO);
			c.waitTicks(14);
			c.takeScreenshot("vertical_tempo_esgotado");
			exigir(servidor.computeOnServer(s -> jogador(s).isAlive()), "morreu antes da hora");
			c.waitForScreen(DeathScreen.class);
			c.waitTicks(5);
			c.takeScreenshot("vertical_morte");

			// Ninguém vivo: a roleta espera. Depois renasce e ela volta sozinha.
			fase(servidor, Fase.INTERVALO);
			c.waitTicks(160);
			exigir(servidor.computeOnServer(s -> Gerenciador.fase() == Fase.INTERVALO), "girou com o jogador morto");
			c.runOnClient(cliente -> cliente.player.respawn());
			c.waitFor(cliente -> cliente.gui.screen() == null);
			fase(servidor, Fase.GIRO);

			// Para no meio do giro: nada pode continuar
			c.waitTicks(20);
			servidor.runCommand("roleta stop");
			c.waitTicks(5);
			c.takeScreenshot("parada");
			c.waitTicks(400);
			exigir(servidor.computeOnServer(s -> Gerenciador.fase() == Fase.PARADA && jogador(s).isAlive()), "continuou depois do stop");

			// Sair do mundo com a roleta ligada
			servidor.runCommand("roleta cores");
			fase(servidor, Fase.GIRO);
		}

		exigir(Gerenciador.fase() == Fase.PARADA, "a roleta sobreviveu ao fechamento do mundo");
	}

	private static void passo(String texto) {
		System.out.println("PASSO|" + texto);
	}

	private static void fase(net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext servidor, Fase fase) {
		servidor.waitFor(s -> Gerenciador.fase() == fase, 600);
		passo("fase " + fase);
	}

	private static ServerPlayer jogador(net.minecraft.server.MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	private static void exigir(boolean certo, String erro) {
		if (!certo) throw new AssertionError(erro);
	}
}
