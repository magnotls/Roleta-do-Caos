package com.nasuke.roletadocaos.teste;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import com.nasuke.roletadocaos.Config;
import com.nasuke.roletadocaos.client.MenuScreen;
import com.nasuke.roletadocaos.cor.Cor;
import com.nasuke.roletadocaos.jogo.Fase;
import com.nasuke.roletadocaos.jogo.Gerenciador;
import com.nasuke.roletadocaos.jogo.Situacao;

/** Joga em um mundo com terreno de verdade: vence, cai, para no meio e fecha o mundo com o buraco aberto. */
@SuppressWarnings("UnstableApiUsage")
public class RoletaClientTest implements FabricClientGameTest {
	private static final int RAIO = 20;
	private static long inicioDoTick;
	private static final Map<Fase, long[]> tempos = new HashMap<>();

	@Override
	public void runTest(ClientGameTestContext c) {
		ServerTickEvents.START_SERVER_TICK.register(s -> inicioDoTick = System.nanoTime());
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			long ns = System.nanoTime() - inicioDoTick;
			long[] t = tempos.computeIfAbsent(Gerenciador.fase(), f -> new long[3]);
			t[0] = Math.max(t[0], ns);
			t[1] += ns;
			t[2]++;
		});
		c.getInput().resizeWindow(1280, 720);
		c.runOnClient(cliente -> {
			cliente.options.guiScale().set(3);
			cliente.options.renderDistance().set(5);
		});
		Config.get().cores_desafio_segundos = 8;
		Config.get().buraco_segundos = 8;
		Config.get().intervalo_segundos = 3;
		BlockPos centro;
		Map<BlockPos, BlockState> antes;
		net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave salvo;

		try (TestSingleplayerContext mundo = c.worldBuilder().setUseConsistentSettings(false)
				.adjustSettings(a -> a.setSeed("nasuke")).create()) {
			TestServerContext s = mundo.getServer();
			salvo = mundo.getWorldSave();
			for (String r : new String[] {"random_tick_speed 0", "spawn_mobs false", "advance_time false", "advance_weather false", "mob_griefing false"}) s.runCommand("gamerule " + r);
			s.runCommand("gamemode survival @a");
			s.runCommand("time set day");
			s.runCommand("weather clear");
			s.runCommand("kill @e[type=!player]");
			mundo.getConnection().waitForChunksRender();

			centro = s.computeOnServer(x -> {
				ServerPlayer j = jogador(x);
				BlockPos p = j.blockPosition();
				ServerLevel m = j.level();
				m.setBlockAndUpdate(p.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
				m.setBlockAndUpdate(p.offset(3, 0, 0), Blocks.CHEST.defaultBlockState());
				((Container) m.getBlockEntity(p.offset(3, 0, 0))).setItem(5, new ItemStack(Items.DIAMOND, 7));
				// Chão maciço, mesmo que o jogador tenha nascido em cima de uma árvore.
				BlockPos.betweenClosed(p.offset(-2, -8, -2), p.offset(2, -2, 2)).forEach(b -> m.setBlockAndUpdate(b, Blocks.STONE.defaultBlockState()));
				// Um pouco de diorito lá embaixo, para o branco ter onde cair.
				BlockPos.betweenClosed(p.offset(-2, -9, -2), p.offset(2, -9, 2)).forEach(b -> m.setBlockAndUpdate(b, Blocks.DIORITE.defaultBlockState()));
				// Um de cada lado: o vermelho tem de ficar, o amarelo tem de sumir.
				m.setBlockAndUpdate(p.offset(-3, 0, -2), Blocks.REDSTONE_ORE.defaultBlockState());
				m.setBlockAndUpdate(p.offset(-3, 0, -3), Blocks.DEEPSLATE_REDSTONE_ORE.defaultBlockState());
				m.setBlockAndUpdate(p.offset(-3, 0, 2), Blocks.GOLD_ORE.defaultBlockState());
				j.teleportTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
				j.getInventory().add(new ItemStack(Items.EMERALD, 3));
				return p;
			});
			c.waitTicks(60);
			antes = s.computeOnServer(x -> foto(x, centro));

			// Mundo novo ainda tem água e lava escorrendo em cavernas: espera parar sozinho (200 ticks sem mudança).
			for (int i = 0; i < 15; i++) {
				c.waitTicks(200);
				Map<BlockPos, BlockState> agora = s.computeOnServer(x -> foto(x, centro));
				int mudou = diferencas(agora, antes);
				antes.putAll(agora);
				passo("sem roleta, mudaram sozinhos: " + mudou);
				if (mudou == 0) break;
			}

			passo("centro " + centro + " blocos " + antes.values().stream().filter(b -> !b.isAir()).count());
			c.runOnClient(cliente -> cliente.player.setXRot(35));

			// 1. Está no vermelho quando zera: sobrevive na ilha
			s.runCommand("roleta cores");
			s.runOnServer(x -> Gerenciador.forcarProximo(Cor.VERMELHO.ordinal()));
			fase(s, Fase.GIRO);
			c.waitTicks(50);
			c.takeScreenshot("giro");
			fase(s, Fase.REVELACAO);
			c.waitTicks(25);
			c.takeScreenshot("revelacao");
			fase(s, Fase.DESAFIO);
			c.waitTicks(60);
			c.takeScreenshot("cronometro");
			exigir(s.computeOnServer(x -> Gerenciador.situacao(jogador(x)) == Situacao.JOGANDO), "venceu antes do zero");
			c.waitTicks(60);
			c.takeScreenshot("cronometro_urgente");
			fase(s, Fase.ONDA);
			for (int i = 0; i < 4; i++) {
				c.waitTicks(13);
				c.takeScreenshot("onda_" + i);
			}
			fase(s, Fase.ABERTO);
			c.waitTicks(14);
			c.takeScreenshot("ilha");
			exigir(s.computeOnServer(x -> Gerenciador.situacao(jogador(x)) == Situacao.VENCEU && jogador(x).isAlive()), "não sobreviveu na cor certa");
			exigir(s.computeOnServer(x -> diferencas(foto(x, centro), antes)) > 5000, "o buraco não abriu");
			exigir(s.computeOnServer(x -> x.overworld().getBlockState(centro.offset(-3, 0, -2)).is(Blocks.REDSTONE_ORE)
					&& x.overworld().getBlockState(centro.offset(-3, 0, -3)).is(Blocks.DEEPSLATE_REDSTONE_ORE)), "minério de redstone sumiu no vermelho");
			exigir(s.computeOnServer(x -> x.overworld().getBlockState(centro.offset(-3, 0, 2)).isAir()), "minério de ouro ficou no vermelho");
			fase(s, Fase.VOLTA);
			c.waitTicks(25);
			c.takeScreenshot("voltando");
			fase(s, Fase.INTERVALO);
			conferir(s, centro, antes, "depois da vitória");

			// 2. Rosa: nada em volta é rosa, então cai até o void
			voltarAoCentro(s, centro);
			c.getInput().resizeWindow(608, 1080);
			s.runOnServer(x -> Gerenciador.forcarProximo(Cor.ROSA.ordinal()));
			fase(s, Fase.GIRO);
			c.waitTicks(50);
			c.takeScreenshot("vertical_giro");
			fase(s, Fase.REVELACAO);
			c.waitTicks(25);
			c.takeScreenshot("vertical_revelacao");
			fase(s, Fase.DESAFIO);
			c.waitTicks(70);
			c.takeScreenshot("vertical_cronometro");
			fase(s, Fase.ONDA);
			c.waitTicks(16);
			c.takeScreenshot("vertical_errou");
			int levou = s.waitFor(x -> !jogador(x).isAlive(), 260);
			passo("morreu " + (levou + 16) + " ticks depois do zero, em Y " + s.computeOnServer(x -> (int) jogador(x).getY()));
			exigir(s.computeOnServer(x -> jogador(x).getY() < jogador(x).level().getMinY()), "morreu antes de chegar ao void");
			c.waitForScreen(DeathScreen.class);
			c.runOnClient(cliente -> cliente.player.respawn());
			c.waitFor(cliente -> cliente.gui.screen() == null);
			c.waitTicks(10);
			c.takeScreenshot("vertical_renasceu");
			exigir(s.computeOnServer(x -> jogador(x).isAlive() && jogador(x).getY() > 30), "renasceu dentro do buraco");
			exigir(s.computeOnServer(x -> jogador(x).getInventory().countItem(Items.EMERALD)) == 3, "perdeu os itens");
			fase(s, Fase.INTERVALO);
			conferir(s, centro, antes, "depois da derrota");

			// 3. Branco: cai no diorito, sobrevive e é esmagado quando o mundo volta
			voltarAoCentro(s, centro);
			s.runOnServer(x -> Gerenciador.forcarProximo(Cor.BRANCO.ordinal()));
			fase(s, Fase.ONDA);
			s.waitFor(x -> Gerenciador.situacao(jogador(x)) == Situacao.QUASE, 120);
			passo("aterrissou em Y " + s.computeOnServer(x -> jogador(x).getY()) + " com vida " + s.computeOnServer(x -> jogador(x).getHealth()));
			exigir(s.computeOnServer(x -> jogador(x).getY() < centro.getY() - 3 && jogador(x).getHealth() < 20), "não caiu no branco com dano");
			c.waitTicks(10);
			c.takeScreenshot("vertical_quase");
			fase(s, Fase.ABERTO);
			c.waitTicks(80);
			c.takeScreenshot("vertical_fuja");
			fase(s, Fase.VOLTA);
			s.waitFor(x -> !jogador(x).isAlive(), 60);
			exigir(s.computeOnServer(x -> Gerenciador.situacao(jogador(x)) == Situacao.ESMAGADO), "não contou como esmagado");
			c.waitForScreen(DeathScreen.class);
			c.waitTicks(25);
			c.takeScreenshot("vertical_esmagado");
			fase(s, Fase.INTERVALO);
			c.runOnClient(cliente -> cliente.player.respawn());
			c.waitFor(cliente -> cliente.gui.screen() == null);
			exigir(s.computeOnServer(x -> jogador(x).getInventory().countItem(Items.EMERALD)) == 3, "esmagado perdeu os itens");
			conferir(s, centro, antes, "depois de esmagar");

			// 3b. Mesma queda, mas sai do buraco a tempo
			c.getInput().resizeWindow(1280, 720);
			voltarAoCentro(s, centro);
			s.runOnServer(x -> Gerenciador.forcarProximo(Cor.BRANCO.ordinal()));
			fase(s, Fase.ONDA);
			s.waitFor(x -> Gerenciador.situacao(jogador(x)) == Situacao.QUASE, 120);
			fase(s, Fase.ABERTO);
			c.waitTicks(40);
			c.takeScreenshot("fuja");
			s.runOnServer(x -> {
				int fx = centro.getX() - 14;
				jogador(x).teleportTo(fx + 0.5, jogador(x).level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, fx, centro.getZ()), centro.getZ() + 0.5);
			});
			fase(s, Fase.INTERVALO);
			c.waitTicks(14);
			c.takeScreenshot("escapou");
			exigir(s.computeOnServer(x -> jogador(x).isAlive() && Gerenciador.situacao(jogador(x)) == Situacao.QUASE), "quem saiu do buraco não escapou");
			conferir(s, centro, antes, "depois da fuga");

			// 3c. Parar com o buraco aberto devolve tudo na hora e não mata
			c.getInput().resizeWindow(1280, 720);
			voltarAoCentro(s, centro);
			s.runOnServer(x -> Gerenciador.forcarProximo(Cor.ROSA.ordinal()));
			fase(s, Fase.ONDA);
			c.waitTicks(50);
			s.runCommand("roleta stop");
			c.waitTicks(5);
			c.takeScreenshot("parada");
			conferir(s, centro, antes, "depois do stop");
			c.waitTicks(100);
			exigir(s.computeOnServer(x -> Gerenciador.fase() == Fase.PARADA && jogador(x).isAlive() && jogador(x).getY() > 30), "o stop não salvou o jogador");
			relatorio("25x25");

			// 4. Quatro chunks, para medir o peso
			s.runCommand("roleta tamanho 32");
			exigir(Config.get().buraco_tamanho == 32, "o comando de tamanho não funcionou");
			voltarAoCentro(s, centro);
			s.runCommand("roleta cores");
			s.runOnServer(x -> Gerenciador.forcarProximo(Cor.VERMELHO.ordinal()));
			fase(s, Fase.ABERTO);
			c.waitTicks(5);
			c.takeScreenshot("ilha_32");
			fase(s, Fase.INTERVALO);
			conferir(s, centro, antes, "depois de 32x32");
			relatorio("32x32");

			// 5. Fecha o mundo com o buraco aberto
			s.runOnServer(x -> Gerenciador.forcarProximo(Cor.VERMELHO.ordinal()));
			fase(s, Fase.ABERTO);
		}

		exigir(!gravouVisaoNoturna(salvo.getSaveDirectory()), "a visão noturna ficou gravada no jogador");
		exigir(Gerenciador.fase() == Fase.PARADA, "a roleta sobreviveu ao fechamento do mundo");

		try (TestSingleplayerContext mundo = salvo.open()) {
			mundo.getConnection().waitForChunksDownload();
			conferir(mundo.getServer(), centro, antes, "depois de reabrir o mundo");
			c.setScreen(MenuScreen::new);
			c.waitTicks(5);
			c.takeScreenshot("menu");

			for (Cor cor : Cor.TODAS) {
				c.setScreen(() -> new CatalogoScreen(cor));
				c.waitTicks(3);
				c.takeScreenshot("catalogo_" + cor.name().toLowerCase(java.util.Locale.ROOT));
			}

			c.setScreen(() -> null);
		}

		passo("tudo certo");
	}

	/** Procura o efeito nos arquivos do mundo salvo: sem o mod, o jogador não pode ficar com ele para sempre. */
	private static boolean gravouVisaoNoturna(java.nio.file.Path pasta) {
		int lidos = 0;

		try (var arquivos = java.nio.file.Files.walk(pasta)) {
			for (var a : arquivos.filter(x -> x.toString().endsWith(".dat")).toList()) {
				try (var dados = new java.util.zip.GZIPInputStream(java.nio.file.Files.newInputStream(a))) {
					String texto = new String(dados.readAllBytes(), java.nio.charset.StandardCharsets.ISO_8859_1);
					if (texto.contains("Inventory")) lidos++;
					if (texto.contains("minecraft:night_vision")) return true;
				} catch (java.util.zip.ZipException e) {
					// Não é um arquivo compactado: não é do jogador.
				}
			}
		} catch (java.io.IOException e) {
			throw new java.io.UncheckedIOException(e);
		}

		exigir(lidos > 0, "não achei os dados do jogador para conferir");
		return false;
	}

	private static void voltarAoCentro(TestServerContext s, BlockPos centro) {
		s.runOnServer(x -> jogador(x).teleportTo(centro.getX() + 0.5, centro.getY(), centro.getZ() + 0.5));
	}

	private static Map<BlockPos, BlockState> foto(MinecraftServer s, BlockPos centro) {
		ServerLevel m = s.overworld();
		Map<BlockPos, BlockState> foto = new HashMap<>();

		for (BlockPos p : BlockPos.betweenClosed(centro.getX() - RAIO, m.getMinY(), centro.getZ() - RAIO,
				centro.getX() + RAIO, centro.getY() + 40, centro.getZ() + RAIO)) foto.put(p.immutable(), semBrilho(m.getBlockState(p)));

		return foto;
	}

	/** Minério de redstone acende quando algo pisa nele, com ou sem roleta. */
	private static BlockState semBrilho(BlockState b) {
		return b.hasProperty(BlockStateProperties.LIT) ? b.setValue(BlockStateProperties.LIT, false) : b;
	}

	private static int diferencas(Map<BlockPos, BlockState> a, Map<BlockPos, BlockState> b) {
		int n = 0;

		for (var e : b.entrySet()) {
			if (a.get(e.getKey()) == e.getValue()) continue;
			if (n++ < 6) passo("  diferente em " + e.getKey() + ": era " + e.getValue() + ", está " + a.get(e.getKey()));
		}

		return n;
	}

	private static void conferir(TestServerContext s, BlockPos centro, Map<BlockPos, BlockState> antes, String quando) {
		int n = s.computeOnServer(x -> diferencas(foto(x, centro), antes));
		passo("blocos diferentes " + quando + ": " + n);
		exigir(n == 0, n + " blocos não voltaram " + quando);
		exigir(s.computeOnServer(x -> x.overworld().getBlockEntity(centro.offset(3, 0, 0)) instanceof Container bau
				&& bau.getItem(5).is(Items.DIAMOND) && bau.getItem(5).getCount() == 7), "o baú perdeu o conteúdo " + quando);
	}

	private static void relatorio(String nome) {
		tempos.forEach((f, t) -> passo("tempo " + nome + " " + f + ": pior " + t[0] / 1_000_000 + " ms, média " + t[1] / Math.max(1, t[2]) / 1000 + " us"));
		tempos.clear();
	}

	private static void passo(String texto) {
		System.out.println("PASSO|" + texto);
	}

	private static void fase(TestServerContext s, Fase fase) {
		s.waitFor(x -> Gerenciador.fase() == fase, 900);
		passo("fase " + fase);
	}

	private static ServerPlayer jogador(MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	private static void exigir(boolean certo, String erro) {
		if (!certo) throw new AssertionError(erro);
	}
}
