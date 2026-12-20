package com.nasuke.roletadocaos.teste;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import com.nasuke.roletadocaos.Config;
import com.nasuke.roletadocaos.jogo.BlocoSorteavel;
import com.nasuke.roletadocaos.jogo.Fase;
import com.nasuke.roletadocaos.jogo.Gerenciador;
import com.nasuke.roletadocaos.jogo.RoletaDosBlocos;
import com.nasuke.roletadocaos.jogo.Situacao;
import com.nasuke.roletadocaos.jogo.Sorteio;

/** Roleta dos Blocos: composição do sorteio, vencer com um bloco da mochila e cair no void. */
@SuppressWarnings("UnstableApiUsage")
public class BlocosClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext c) {
		Config cfg = Config.get();
		exigir(cfg.blocos_facil_segundos == 30 && cfg.blocos_medio_segundos == 120 && cfg.blocos_dificil_segundos == 300, "tempos padrão errados");
		c.getInput().resizeWindow(1280, 720);
		c.runOnClient(cliente -> {
			cliente.options.guiScale().set(3);
			cliente.options.renderDistance().set(5);
		});
		cfg.buraco_segundos = 4;
		cfg.intervalo_segundos = 3;

		try (TestSingleplayerContext mundo = c.worldBuilder().setUseConsistentSettings(false).adjustSettings(a -> a.setSeed("nasuke")).create()) {
			TestServerContext s = mundo.getServer();
			for (String r : new String[] {"spawn_mobs false", "advance_time false", "advance_weather false"}) s.runCommand("gamerule " + r);
			s.runCommand("gamemode survival @a");
			s.runCommand("time set day");
			mundo.getConnection().waitForChunksRender();
			BlockPos p = s.computeOnServer(x -> jogador(x).blockPosition().immutable());
			String antes = s.computeOnServer(x -> terreno(x, p));
			s.runOnServer(x -> jogador(x).getInventory().add(new ItemStack(Items.CRAFTING_TABLE, 2)));

			// Sorteio: 10 diferentes, 5/3/2, nunca o mesmo em seguida, e a mochila é evitada em 70% dos giros
			s.runOnServer(x -> {
				RoletaDosBlocos r = RoletaDosBlocos.INSTANCIA;
				RandomSource sorte = RandomSource.create(9);
				int bancada = BlocoSorteavel.indice("BANCADA");
				int anterior = -1;
				int comBancada = 0;
				int[] niveis = new int[3];

				for (int i = 0; i < 4000; i++) {
					Sorteio g = r.sortear(List.of(jogador(x)), sorte, -1);
					Set<Integer> dif = new HashSet<>();
					int[] n = new int[3];

					for (Sorteio.Fatia f : g.fatias()) {
						dif.add(f.cor());
						n[BlocoSorteavel.TODOS.get(f.cor()).nivel().ordinal()]++;
					}

					exigir(dif.size() == 10 && n[0] == 5 && n[1] == 3 && n[2] == 2, "composição errada");
					exigir(g.cor() != anterior, "repetiu o bloco");
					exigir(g.fatias().get((int) (g.graus() / 36)).cor() == g.cor(), "o ponteiro para na fatia errada");
					anterior = g.cor();
					niveis[BlocoSorteavel.TODOS.get(g.cor()).nivel().ordinal()]++;
					if (dif.contains(bancada)) comBancada++;
				}

				r.comecar();
				System.out.println("PASSO|blocos: " + BlocoSorteavel.TODOS.size() + " na lista; níveis " + java.util.Arrays.toString(niveis)
						+ "; bancada em " + comBancada / 40f + "% dos giros (sem a regra seriam uns 55%)");
				exigir(comBancada > 4000 * 0.12 && comBancada < 4000 * 0.22, "a regra da mochila não está em 70%");
			});

			// 1. Bancada: está na mochila, coloca no chão e se salva
			cfg.blocos_facil_segundos = 11;
			s.runCommand("roleta blocos");
			s.runOnServer(x -> Gerenciador.forcarProximo(BlocoSorteavel.indice("BANCADA")));
			fase(s, Fase.GIRO);
			c.waitTicks(30);
			c.takeScreenshot("blocos_giro");
			fase(s, Fase.REVELACAO);
			c.waitTicks(25);
			c.takeScreenshot("blocos_revelacao");
			fase(s, Fase.DESAFIO);
			c.waitTicks(40);
			c.takeScreenshot("blocos_procura");
			c.waitTicks(70);
			c.takeScreenshot("blocos_procura_limpa");
			s.runOnServer(x -> {
				ServerPlayer j = jogador(x);
				BlockPos q = j.blockPosition();
				j.level().setBlockAndUpdate(q.below(), Blocks.CRAFTING_TABLE.defaultBlockState());
				j.teleportTo(q.getX() + 0.5, q.getY(), q.getZ() + 0.5);
			});
			fase(s, Fase.ABERTO);
			c.waitTicks(10);
			c.takeScreenshot("blocos_ilha");
			exigir(s.computeOnServer(x -> jogador(x).isAlive() && Gerenciador.situacao(jogador(x)) == Situacao.VENCEU), "não se salvou na bancada");
			exigir(s.computeOnServer(x -> x.overworld().getBlockState(jogador(x).blockPosition().below(2)).isAir()), "sobrou outro bloco embaixo");

			// 2. Obsidiana na tela vertical: não tem nenhuma, vai para o void
			cfg.blocos_dificil_segundos = 6;
			c.getInput().resizeWindow(608, 1080);
			fase(s, Fase.INTERVALO);
			s.runOnServer(x -> Gerenciador.forcarProximo(BlocoSorteavel.indice("OBSIDIANA")));
			fase(s, Fase.GIRO);
			c.waitTicks(50);
			c.takeScreenshot("blocos_vertical_giro");
			fase(s, Fase.REVELACAO);
			c.waitTicks(25);
			c.takeScreenshot("blocos_vertical_revelacao");
			fase(s, Fase.DESAFIO);
			c.waitTicks(40);
			c.takeScreenshot("blocos_vertical_procura");
			s.waitFor(x -> !jogador(x).isAlive(), 400);
			exigir(s.computeOnServer(x -> jogador(x).getY() < jogador(x).level().getMinY()), "não caiu no void");
			c.waitForScreen(DeathScreen.class);
			c.runOnClient(cliente -> cliente.player.respawn());
			c.waitFor(cliente -> cliente.gui.screen() == null);
			c.waitTicks(5);
			exigir(s.computeOnServer(x -> jogador(x).getInventory().countItem(Items.CRAFTING_TABLE)) == 2, "perdeu os itens");
			s.runCommand("roleta stop");
			exigir(s.computeOnServer(x -> terreno(x, p)).equals(antes), "o terreno não voltou");
			System.out.println("PASSO|terreno igual; três abaixo: " + s.computeOnServer(x -> x.overworld().getBlockState(p.below(3)).getBlock()));
			c.getInput().resizeWindow(1280, 720);
			c.waitTicks(20);
		}

		System.out.println("PASSO|blocos: tudo certo");
	}

	/** Fotografa os blocos embaixo e em volta do ponto de partida, para comparar depois. */
	private static String terreno(MinecraftServer s, BlockPos p) {
		StringBuilder t = new StringBuilder();

		for (int y = 2; y <= 60; y++) {
			for (int x = -6; x <= 6; x += 3) t.append(BuiltInRegistries.BLOCK.getKey(s.overworld().getBlockState(p.offset(x, -y, x)).getBlock()).getPath()).append(' ');
		}

		return t.toString();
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
