package com.nasuke.roletadocaos.teste;

import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import com.nasuke.roletadocaos.Config;
import com.nasuke.roletadocaos.jogo.Fase;
import com.nasuke.roletadocaos.jogo.Gerenciador;
import com.nasuke.roletadocaos.jogo.ItemSorteavel;
import com.nasuke.roletadocaos.jogo.Situacao;

/** Roleta de Crafting (fabricar de verdade, não só ter) e o ambiente sempre claro. */
@SuppressWarnings("UnstableApiUsage")
public class CraftingClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext c) {
		Config cfg = Config.get();
		exigir(cfg.crafting_facil_segundos == 60 && cfg.crafting_medio_segundos == 240 && cfg.crafting_dificil_segundos == 600 && cfg.intervalo_segundos == 10, "tempos padrão errados");
		c.getInput().resizeWindow(1280, 720);
		c.runOnClient(cliente -> {
			cliente.options.guiScale().set(3);
			cliente.options.renderDistance().set(5);
		});
		cfg.buraco_segundos = 4;

		try (TestSingleplayerContext mundo = c.worldBuilder().setUseConsistentSettings(false).adjustSettings(a -> a.setSeed("nasuke")).create()) {
			TestServerContext s = mundo.getServer();
			s.runCommand("gamerule spawn_mobs false");
			s.runCommand("gamemode survival @a");
			s.runCommand("time set midnight");
			s.runCommand("weather rain");
			mundo.getConnection().waitForChunksRender();
			BlockPos p = s.computeOnServer(x -> jogador(x).blockPosition().immutable());
			String antes = s.computeOnServer(x -> terreno(x, p));
			c.waitTicks(120);
			c.takeScreenshot("luz_antes");
			claro(c, s, "ao abrir o mundo, sem roleta");

			// Sem roleta ligada, morrer de qualquer outra coisa também não derruba os itens
			s.runOnServer(x -> jogador(x).getInventory().add(new ItemStack(Items.EMERALD, 3)));
			s.runCommand("kill @a");
			c.waitForScreen(DeathScreen.class);
			c.runOnClient(cliente -> cliente.player.respawn());
			c.waitFor(cliente -> cliente.gui.screen() == null);
			c.waitTicks(5);
			exigir(s.computeOnServer(x -> jogador(x).getInventory().countItem(Items.EMERALD)) == 3, "perdeu os itens em uma morte comum");
			claro(c, s, "depois de renascer, sem roleta");
			s.runOnServer(x -> jogador(x).teleportTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5));
			c.waitTicks(10);

			// Já tem gravetos: não pode valer. Também leva tábuas para fabricar.
			s.runOnServer(x -> {
				jogador(x).getInventory().add(new ItemStack(Items.STICK, 5));
			});
			cfg.crafting_facil_segundos = 20;
			s.runCommand("roleta crafting");
			s.runOnServer(x -> Gerenciador.forcarProximo(ItemSorteavel.indice("GRAVETOS")));
			fase(s, Fase.GIRO);
			c.waitTicks(45);
			c.takeScreenshot("crafting_giro");
			exigir(s.computeOnServer(x -> x.overworld().getSkyDarken() == 0 && !x.overworld().isRaining()), "não ficou de dia e sem chuva");
			exigir(c.computeOnClient(cliente -> cliente.level.getRainLevel(1) == 0), "ainda chove na tela");
			exigir(s.computeOnServer(x -> {
				var e = jogador(x).getEffect(MobEffects.NIGHT_VISION);
				return e != null && e.isInfiniteDuration() && !e.isVisible() && !e.showIcon();
			}), "sem visão noturna, ou ela aparece na tela");
			fase(s, Fase.REVELACAO);
			c.waitTicks(25);
			c.takeScreenshot("crafting_revelacao");
			fase(s, Fase.DESAFIO);
			c.waitTicks(40);
			c.takeScreenshot("crafting_procura");
			exigir(s.computeOnServer(x -> Gerenciador.situacao(jogador(x)) == Situacao.JOGANDO), "venceu só por já ter o item");
			c.runOnClient(cliente -> cliente.gui.setScreen(new InventoryScreen(cliente.player)));
			c.waitTicks(10);
			c.takeScreenshot("crafting_inventario");

			// Fabrica pela grade do inventário, pelo mesmo caminho do shift+clique
			s.runOnServer(x -> {
				var menu = jogador(x).inventoryMenu;
				menu.getSlot(1).set(new ItemStack(Items.OAK_PLANKS));
				menu.getSlot(3).set(new ItemStack(Items.OAK_PLANKS));
				exigir(menu.getSlot(0).getItem().is(Items.STICK), "a receita não apareceu na grade");
				menu.quickMoveStack(jogador(x), 0);
			});
			s.waitFor(x -> Gerenciador.situacao(jogador(x)) == Situacao.VENCEU, 10);
			c.waitTicks(12);
			c.takeScreenshot("crafting_vitoria");
			exigir(s.computeOnServer(x -> Gerenciador.fase() == Fase.INTERVALO), "a rodada não acabou ao fabricar");
			exigir(s.computeOnServer(x -> terreno(x, p)).equals(antes), "abriu buraco mesmo com vitória");
			c.setScreen(() -> null);

			// Caverna: visão noturna
			s.runOnServer(x -> {
				BlockPos q = new BlockPos(p.getX() + 40, 20, p.getZ() + 40);
				BlockPos.betweenClosed(q.offset(-4, 0, -4), q.offset(4, 4, 8)).forEach(b -> x.overworld().setBlockAndUpdate(b, Blocks.AIR.defaultBlockState()));
				BlockPos.betweenClosed(q.offset(-4, -1, -4), q.offset(4, -1, 8)).forEach(b -> x.overworld().setBlockAndUpdate(b, Blocks.STONE.defaultBlockState()));
				jogador(x).teleportTo(q.getX() + 0.5, 20, q.getZ() + 0.5);
			});
			c.waitTicks(30);
			c.takeScreenshot("luz_caverna");
			s.runOnServer(x -> jogador(x).teleportTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5));

			// Dez segundos até o próximo giro: 12 ticks do print, 30 da caverna e o resto aqui
			int espera = 42 + s.waitFor(x -> Gerenciador.fase() == Fase.GIRO, 300);
			System.out.println("PASSO|espera até o próximo giro: " + espera + " ticks");
			exigir(espera > 185 && espera < 215, "a espera não é de 10 segundos: " + espera);

			// Bolo, na vertical: não consegue e cai, sem nada para segurar
			cfg.crafting_dificil_segundos = 7;
			c.getInput().resizeWindow(608, 1080);
			s.runCommand("roleta stop");
			c.waitTicks(5);
			claro(c, s, "depois do stop");
			s.runCommand("roleta crafting");
			s.runOnServer(x -> Gerenciador.forcarProximo(ItemSorteavel.indice("BOLO")));
			fase(s, Fase.GIRO);
			c.waitTicks(50);
			c.takeScreenshot("crafting_vertical_giro");
			fase(s, Fase.REVELACAO);
			c.waitTicks(25);
			c.takeScreenshot("crafting_vertical_revelacao");
			fase(s, Fase.DESAFIO);
			c.waitTicks(10);
			c.runOnClient(cliente -> cliente.gui.setScreen(new InventoryScreen(cliente.player)));
			c.waitTicks(10);
			c.takeScreenshot("crafting_vertical_inventario");
			fase(s, Fase.ONDA);
			c.waitTicks(5);
			exigir(c.computeOnClient(cliente -> cliente.gui.screen() == null), "o inventário ficou aberto na queda");
			s.waitFor(x -> !jogador(x).isAlive(), 400);
			exigir(s.computeOnServer(x -> jogador(x).getY() < jogador(x).level().getMinY()), "não caiu no void");
			c.waitForScreen(DeathScreen.class);
			c.runOnClient(cliente -> cliente.player.respawn());
			c.waitFor(cliente -> cliente.gui.screen() == null);
			c.waitTicks(30);
			exigir(s.computeOnServer(x -> jogador(x).getInventory().countItem(Items.EMERALD)) == 3, "perdeu os itens");
			exigir(s.computeOnServer(x -> jogador(x).getEffect(MobEffects.NIGHT_VISION) != null), "renasceu sem visão noturna");
			s.runCommand("roleta stop");
			exigir(s.computeOnServer(x -> terreno(x, p)).equals(antes), "o terreno não voltou");
			System.out.println("PASSO|terreno igual; três abaixo: " + s.computeOnServer(x -> x.overworld().getBlockState(p.below(3)).getBlock()));
			c.getInput().resizeWindow(1280, 720);
			c.waitTicks(20);
		}

		System.out.println("PASSO|crafting: tudo certo, " + ItemSorteavel.TODOS.size() + " itens");
	}

	/** Fotografa os blocos embaixo e em volta do ponto de partida, para comparar depois. */
	private static String terreno(MinecraftServer s, BlockPos p) {
		StringBuilder t = new StringBuilder();

		for (int y = 2; y <= 60; y++) {
			for (int x = -6; x <= 6; x += 3) t.append(BuiltInRegistries.BLOCK.getKey(s.overworld().getBlockState(p.offset(x, -y, x)).getBlock()).getPath()).append(' ');
		}

		return t.toString();
	}

	private static void claro(ClientGameTestContext c, TestServerContext s, String quando) {
		exigir(s.computeOnServer(x -> x.overworld().getSkyDarken() == 0 && !x.overworld().isRaining()), "não está de dia e sem chuva " + quando);
		exigir(c.computeOnClient(cliente -> cliente.level.getRainLevel(1) == 0), "chove na tela " + quando);
		exigir(c.computeOnClient(cliente -> cliente.player.hasEffect(MobEffects.NIGHT_VISION)), "sem visão noturna " + quando);
		System.out.println("PASSO|claro " + quando);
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
