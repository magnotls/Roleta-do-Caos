package com.nasuke.roletadocaos.teste;

import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import com.nasuke.roletadocaos.Config;
import com.nasuke.roletadocaos.client.MenuScreen;
import com.nasuke.roletadocaos.cor.Cor;
import com.nasuke.roletadocaos.jogo.BlocoSorteavel;
import com.nasuke.roletadocaos.jogo.Fase;
import com.nasuke.roletadocaos.jogo.Gerenciador;
import com.nasuke.roletadocaos.jogo.ItemSorteavel;

/** Troll Color, comandos com escolha (espera escondida, uma rodada só) e a Roleta da Morte esperando cores. */
@SuppressWarnings("UnstableApiUsage")
public class TrollClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext c) {
		Config cfg = Config.get();
		exigir(cfg.troll_desafio_segundos == 15 && cfg.espera_comando_segundos == 5 && cfg.morte_minimo_de_cores == 3, "valores padrão errados");
		c.getInput().resizeWindow(1280, 720);
		c.runOnClient(cliente -> {
			cliente.options.guiScale().set(3);
			cliente.options.renderDistance().set(5);
		});
		cfg.buraco_segundos = 3;

		try (TestSingleplayerContext mundo = c.worldBuilder().setUseConsistentSettings(false).adjustSettings(a -> a.setSeed("nasuke")).create()) {
			TestServerContext s = mundo.getServer();
			s.runCommand("gamerule spawn_mobs false");
			s.runCommand("gamemode survival @a");
			mundo.getConnection().waitForChunksRender();
			c.waitTicks(40);

			// /roleta cor marrom cocô: 5 segundos escondido, depois uma rodada que cai no marrom mostrando "COCÔ"
			int antes = s.computeOnServer(MinecraftServer::getTickCount);
			s.runCommand("roleta cor marrom cocô");
			c.waitTicks(40);
			exigir(s.computeOnServer(x -> Gerenciador.fase() == Fase.INTERVALO), "a roleta começou antes dos 5 segundos");
			c.takeScreenshot("troll_espera_escondida");
			fase(s, Fase.GIRO);
			int esperou = s.computeOnServer(MinecraftServer::getTickCount) - antes;
			System.out.println("TESTE|espera escondida: " + esperou + " ticks");
			exigir(esperou >= 95 && esperou <= 110, "a espera não foi de 5 segundos: " + esperou);
			exigir(s.computeOnServer(x -> Gerenciador.sorteio().cor() == Cor.MARROM.ordinal()), "não caiu no marrom");
			exigir(s.computeOnServer(x -> Gerenciador.palavra().equals("COCÔ")), "a palavra não é COCÔ: " + s.computeOnServer(x -> Gerenciador.palavra()));
			c.waitTicks(30);
			c.takeScreenshot("troll_girando");
			fase(s, Fase.REVELACAO);
			c.waitTicks(15);
			c.takeScreenshot("troll_revelacao_coco");
			fase(s, Fase.DESAFIO);
			c.waitTicks(40);
			c.takeScreenshot("troll_desafio");
			c.getInput().resizeWindow(608, 1080);
			c.waitTicks(10);
			c.takeScreenshot("troll_desafio_vertical");
			c.getInput().resizeWindow(1280, 720);

			// Acaba sozinha depois de uma rodada e não gira de novo
			s.waitFor(x -> Gerenciador.fase() == Fase.PARADA, 2400);
			renascer(c);
			c.waitTicks(260);
			exigir(s.computeOnServer(x -> Gerenciador.fase() == Fase.PARADA), "girou de novo depois da rodada pedida por comando");

			// Sem palavra: aparece o nome da cor
			s.runCommand("roleta cor azul");
			fase(s, Fase.GIRO);
			exigir(s.computeOnServer(x -> Gerenciador.sorteio().cor() == Cor.AZUL.ordinal() && Gerenciador.palavra().isEmpty()), "cor sem palavra errada");
			fase(s, Fase.REVELACAO);
			c.waitTicks(15);
			c.takeScreenshot("troll_revelacao_azul");
			s.runCommand("roleta stop");

			// Escolha nas outras roletas
			s.runCommand("roleta cores vermelho");
			fase(s, Fase.GIRO);
			exigir(s.computeOnServer(x -> Gerenciador.sorteio().cor() == Cor.VERMELHO.ordinal()), "Roleta das Cores não caiu no vermelho");
			s.runCommand("roleta stop");
			s.runCommand("roleta morte rosa");
			fase(s, Fase.GIRO);
			exigir(s.computeOnServer(x -> Gerenciador.sorteio().cor() == Cor.ROSA.ordinal()), "Roleta da Morte não caiu no rosa");
			s.runCommand("roleta stop");
			s.runCommand("roleta crafting gravetos");
			fase(s, Fase.GIRO);
			exigir(s.computeOnServer(x -> Gerenciador.sorteio().cor() == ItemSorteavel.indice("GRAVETOS")), "Crafting não caiu nos gravetos");
			s.runCommand("roleta stop");
			String bloco = BlocoSorteavel.TODOS.get(3).pt();
			s.runCommand("roleta blocos " + bloco.toLowerCase());
			fase(s, Fase.GIRO);
			exigir(s.computeOnServer(x -> Gerenciador.sorteio().cor() == 3), "Blocos não caiu em " + bloco);
			c.waitTicks(80);
			c.takeScreenshot("blocos_escolhido");
			s.runCommand("roleta stop");

			// Troll pelo comando sem escolha: roda sem parar, como pelo menu
			s.runCommand("roleta troll");
			fase(s, Fase.GIRO);
			c.waitTicks(20);
			c.takeScreenshot("troll_continua_girando");
			s.runCommand("roleta stop");

			// Roleta da Morte no sorteio: no céu, sem cores por perto, ela espera
			s.runCommand("gamemode creative @a");
			s.runOnServer(x -> {
				ServerPlayer p = jogador(x);
				p.getAbilities().flying = true;
				p.onUpdateAbilities();
				p.teleportTo(p.getX(), 290, p.getZ());
			});
			c.waitTicks(20);
			s.runCommand("roleta morte");
			c.waitTicks(80);
			exigir(s.computeOnServer(x -> Gerenciador.fase() == Fase.INTERVALO), "a Roleta da Morte girou sem cores por perto");
			// Chão com bastante cor: aí ela gira
			s.runOnServer(x -> {
				ServerPlayer p = jogador(x);
				p.teleportTo(p.getX(), 205, p.getZ());
			});
			s.runCommand("execute at @a run fill ~-4 ~-1 ~-4 ~-1 ~-1 ~4 minecraft:redstone_block");
			s.runCommand("execute at @a run fill ~ ~-1 ~-4 ~2 ~-1 ~4 minecraft:lapis_block");
			s.runCommand("execute at @a run fill ~3 ~-1 ~-4 ~5 ~-1 ~4 minecraft:gold_block");
			fase(s, Fase.GIRO);
			s.runCommand("roleta stop");

			// Menu com o botão novo
			c.runOnClient(cliente -> cliente.gui.setScreen(new MenuScreen()));
			c.waitTicks(10);
			c.takeScreenshot("menu_com_troll");
			c.runOnClient(cliente -> cliente.gui.setScreen(null));
			System.out.println("TESTE|troll tudo certo");
		}
	}

	private static void renascer(ClientGameTestContext c) {
		if (c.computeOnClient(cliente -> cliente.gui.screen() instanceof DeathScreen)) {
			c.runOnClient(cliente -> cliente.player.respawn());
			c.waitFor(cliente -> cliente.gui.screen() == null);
		}
	}

	private static void fase(TestServerContext s, Fase fase) {
		s.waitFor(x -> Gerenciador.fase() == fase, 900);
	}

	private static ServerPlayer jogador(MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	private static void exigir(boolean certo, String erro) {
		if (!certo) throw new AssertionError(erro);
	}
}
