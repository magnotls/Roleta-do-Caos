package com.nasuke.roletadocaos.teste;

import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import com.nasuke.roletadocaos.Config;
import com.nasuke.roletadocaos.cor.Cor;
import com.nasuke.roletadocaos.jogo.Fase;
import com.nasuke.roletadocaos.jogo.Gerenciador;
import com.nasuke.roletadocaos.jogo.RoletaDaMorte;
import com.nasuke.roletadocaos.jogo.Situacao;
import com.nasuke.roletadocaos.jogo.Sorteio;

/** Roleta da Morte: sorteio pelas cores em volta, sobreviver, encostar e não repetir cor. */
@SuppressWarnings("UnstableApiUsage")
public class MorteClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext c) {
		exigir(Config.get().morte_segundos == 60 && Config.get().morte_intervalo_segundos == 10, "tempos padrão errados");
		c.getInput().resizeWindow(1280, 720);
		c.runOnClient(cliente -> {
			cliente.options.guiScale().set(3);
			cliente.options.renderDistance().set(5);
		});
		Config.get().morte_segundos = 8;
		Config.get().morte_intervalo_segundos = 3;

		try (TestSingleplayerContext mundo = c.worldBuilder().setUseConsistentSettings(false).adjustSettings(a -> a.setSeed("nasuke")).create()) {
			TestServerContext s = mundo.getServer();
			for (String r : new String[] {"spawn_mobs false", "advance_time false", "advance_weather false"}) s.runCommand("gamerule " + r);
			s.runCommand("gamemode survival @a");
			s.runCommand("time set day");
			s.runCommand("kill @e[type=!player]");
			mundo.getConnection().waitForChunksRender();

			// Um palco de areia no meio do mato
			BlockPos p = s.computeOnServer(x -> {
				ServerPlayer j = jogador(x);
				BlockPos q = j.blockPosition();
				ServerLevel m = j.level();

				BlockPos.betweenClosed(q.offset(-2, 0, -2), q.offset(2, 3, 2)).forEach(b -> m.setBlockAndUpdate(b, Blocks.AIR.defaultBlockState()));
				BlockPos.betweenClosed(q.offset(-2, -1, -2), q.offset(2, -1, 2)).forEach(b -> m.setBlockAndUpdate(b, Blocks.SANDSTONE.defaultBlockState()));
				j.getInventory().add(new ItemStack(Items.EMERALD, 3));
				return q.immutable();
			});
			volta(s, p);
			c.waitTicks(20);

			// O que é encostar
			contato(c, s, p, Blocks.OAK_LEAVES, p.offset(1, 0, 0), 0.5, false, "folha a meio bloco de distância");
			contato(c, s, p, Blocks.OAK_LEAVES, p.offset(1, 0, 0), 0.7, true, "folha encostada no braço");
			contato(c, s, p, Blocks.SHORT_GRASS, p, 0.5, true, "dentro do mato");
			contato(c, s, p, Blocks.SHORT_GRASS, p.offset(1, 0, 0), 0.5, false, "mato no bloco vizinho");
			contato(c, s, p, Blocks.GRASS_BLOCK, p.below(), 0.5, true, "em cima da grama");
			contato(c, s, p, Blocks.GRASS_BLOCK, p.offset(1, -1, 0), 0.75, false, "pontinha do pé na grama vizinha");

			// 1. Verde: fica na areia e se salva
			s.runCommand("roleta morte");
			s.runOnServer(x -> Gerenciador.forcarProximo(Cor.VERDE.ordinal()));
			fase(s, Fase.GIRO);
			Sorteio giro = s.computeOnServer(x -> Gerenciador.sorteio());
			mostrar(giro);
			float soma = 0;
			for (Sorteio.Fatia f : giro.fatias()) soma += f.graus();
			exigir(Math.abs(soma - 360) < 0.1, "as fatias não fecham o círculo: " + soma);
			exigir(giro.fatias().stream().anyMatch(f -> f.cor() == Cor.VERDE.ordinal() && Math.abs(f.graus() - 198) < 1), "verde não tem 55%");
			// Confere por fora: cada cor da roleta tem mesmo um bloco por perto
			String falsas = s.computeOnServer(x -> {
				var faltam = new java.util.HashMap<Cor, String>();
				giro.fatias().forEach(f -> faltam.put(Cor.TODAS[f.cor()], ""));

				for (BlockPos b : BlockPos.betweenClosed(p.offset(-20, -12, -20), p.offset(20, 12, 20))) {
					var bloco = x.overworld().getBlockState(b);

					for (Cor cor : com.nasuke.roletadocaos.cor.ClassificadorDeCores.doBloco(bloco, x.overworld(), b)) {
						if (faltam.remove(cor) != null) System.out.println("PASSO|" + cor + " por causa de " + bloco.getBlock());
					}
				}

				return faltam.keySet().toString();
			});
			exigir(falsas.equals("[]"), "cores na roleta que não existem por perto: " + falsas);
			c.waitTicks(30);
			c.takeScreenshot("morte_giro");
			fase(s, Fase.REVELACAO);
			c.waitTicks(25);
			c.takeScreenshot("morte_revelacao");
			fase(s, Fase.PREPARO);
			c.waitTicks(35);
			c.takeScreenshot("morte_preparo");
			fase(s, Fase.PROIBIDO);
			c.waitTicks(10);
			c.takeScreenshot("morte_valendo");
			c.waitTicks(60);
			c.takeScreenshot("morte_proibido");
			fase(s, Fase.INTERVALO);
			exigir(s.computeOnServer(x -> jogador(x).isAlive() && Gerenciador.situacao(jogador(x)) == Situacao.VENCEU), "não se salvou");
			c.waitTicks(14);
			c.takeScreenshot("morte_salvo");

			// 2. Sem forçar: não pode repetir o verde
			c.getInput().resizeWindow(608, 1080);
			fase(s, Fase.GIRO);
			Sorteio segundo = s.computeOnServer(x -> Gerenciador.sorteio());
			mostrar(segundo);
			exigir(segundo.fatias().stream().noneMatch(f -> f.cor() == Cor.VERDE.ordinal()), "o verde voltou para a roleta");
			s.runCommand("roleta stop");

			// 3. Amarelo: continua em cima da areia quando começa a valer
			s.runCommand("roleta morte");
			s.runOnServer(x -> Gerenciador.forcarProximo(Cor.AMARELO.ordinal()));
			fase(s, Fase.GIRO);
			c.waitTicks(50);
			c.takeScreenshot("morte_vertical_giro");
			fase(s, Fase.PREPARO);
			c.waitTicks(50);
			c.takeScreenshot("morte_vertical_preparo");
			exigir(s.computeOnServer(x -> jogador(x).isAlive()), "morreu antes de valer");
			s.waitFor(x -> !jogador(x).isAlive(), 120);
			exigir(s.computeOnServer(x -> Gerenciador.situacao(jogador(x)) == Situacao.TOCOU), "não contou como toque");
			c.waitForScreen(DeathScreen.class);
			c.waitTicks(25);
			c.takeScreenshot("morte_vertical_tocou");
			c.runOnClient(cliente -> cliente.player.respawn());
			c.waitFor(cliente -> cliente.gui.screen() == null);
			c.waitTicks(5);
			exigir(s.computeOnServer(x -> jogador(x).getInventory().countItem(Items.EMERALD)) == 3, "perdeu os itens");
			s.runCommand("roleta stop");
			c.getInput().resizeWindow(1280, 720);
			c.waitTicks(20);

			// Um lago por perto tem de entrar na roleta
			volta(s, p);
			s.runOnServer(x -> BlockPos.betweenClosed(p.offset(-14, -9, 5), p.offset(-5, -9, 14)).forEach(b -> {
				for (int y = 0; y < 14; y++) x.overworld().setBlock(b.above(y), (y == 0 ? Blocks.WATER : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}));
			exigir(s.computeOnServer(x -> {
				RoletaDaMorte.INSTANCIA.comecar();
				Sorteio g = RoletaDaMorte.INSTANCIA.sortear(java.util.List.of(jogador(x)), net.minecraft.util.RandomSource.create(1), -1);
				mostrar(g);
				return g.fatias().stream().anyMatch(f -> f.cor() == Cor.AZUL.ordinal());
			}), "a água não entrou na roleta");

			// 4. Muitos giros seguidos: cada cor só volta depois que as outras acabam, e nunca em sequência
			volta(s, p);
			c.waitTicks(5);
			String ordem = s.computeOnServer(x -> {
				RoletaDaMorte r = RoletaDaMorte.INSTANCIA;
				r.comecar();
				var sorte = net.minecraft.util.RandomSource.create(5);
				StringBuilder saiu = new StringBuilder();
				int anterior = -1;

				for (int i = 0; i < 30; i++) {
					long t0 = System.nanoTime();
					Sorteio g = r.sortear(java.util.List.of(jogador(x)), sorte, -1);
					if (i == 29) System.out.println("PASSO|leitura das cores: " + (System.nanoTime() - t0) / 1_000_000 + " ms");
					exigir(g.cor() != anterior, "repetiu " + Cor.TODAS[g.cor()]);
					exigir(g.fatias().get(fatiaEm(g)).cor() == g.cor(), "o ponteiro para na fatia errada");
					anterior = g.cor();
					saiu.append(Cor.TODAS[g.cor()].pt).append(' ');
				}

				r.comecar();
				return saiu.toString();
			});
			System.out.println("PASSO|ordem: " + ordem);
		}

		System.out.println("PASSO|morte: tudo certo");
	}

	private static int fatiaEm(Sorteio g) {
		float soma = 0;

		for (int i = 0; i < g.fatias().size(); i++) {
			soma += g.fatias().get(i).graus();
			if (g.graus() < soma) return i;
		}

		return -1;
	}

	private static void contato(ClientGameTestContext c, TestServerContext s, BlockPos p, Block bloco, BlockPos onde, double x, boolean esperado, String caso) {
		var antes = s.computeOnServer(v -> v.overworld().getBlockState(onde));
		s.runOnServer(v -> {
			v.overworld().setBlock(onde, bloco.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			jogador(v).teleportTo(p.getX() + x, p.getY(), p.getZ() + 0.5);
		});
		c.waitTicks(6);
		boolean tocou = s.computeOnServer(v -> RoletaDaMorte.INSTANCIA.tocando(jogador(v), Cor.VERDE.ordinal()) != null);
		exigir(tocou == esperado, caso + ": deveria dar " + esperado);
		s.runOnServer(v -> v.overworld().setBlock(onde, antes, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
		System.out.println("PASSO|contato ok: " + caso + " = " + tocou);
	}

	private static void mostrar(Sorteio g) {
		StringBuilder t = new StringBuilder("PASSO|roleta:");
		g.fatias().forEach(f -> t.append(' ').append(Cor.TODAS[f.cor()].pt).append('=').append(Math.round(f.graus() / 3.6f)).append('%'));
		System.out.println(t + " -> " + Cor.TODAS[g.cor()].pt);
	}

	private static void volta(TestServerContext s, BlockPos p) {
		s.runOnServer(x -> jogador(x).teleportTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5));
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
