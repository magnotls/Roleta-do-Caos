package com.nasuke.roletadocaos.jogo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.nasuke.roletadocaos.Config;
import com.nasuke.roletadocaos.cor.ClassificadorDeCores;
import com.nasuke.roletadocaos.cor.Cor;

/**
 * A cor sorteada fica proibida: encostou, morreu.
 *
 * <p>Só entram na roleta as cores visíveis em volta dos jogadores. A mais comum tem 55% de chance, e o
 * tamanho de cada fatia é a chance de verdade. Uma cor não se repete enquanto houver outra disponível.
 */
public final class RoletaDaMorte implements Modalidade {
	public static final RoletaDaMorte INSTANCIA = new RoletaDaMorte();

	private static final float CHANCE_DA_MAIS_COMUM = 0.55f;
	private static final int RAIO = 20;
	private static final int ABAIXO = 12;
	private static final int ACIMA = 12;
	/** Com menos blocos à vista do que isso, a cor não ameaça ninguém e fica de fora. */
	private static final int MINIMO_DE_BLOCOS = 12;
	private static final int MAXIMO_DE_FATIAS = 9;
	private static final double ENCOSTAR = 0.02;

	private final Set<Cor> usadas = EnumSet.noneOf(Cor.class);
	private Cor ultima;

	private RoletaDaMorte() {
	}

	@Override
	public String id() {
		return "morte";
	}

	@Override
	public void comecar() {
		usadas.clear();
		ultima = null;
	}

	@Override
	public boolean proibida() {
		return true;
	}

	@Override
	public int ticksDoDesafio(int resultado) {
		return Config.ticks(Config.get().morte_segundos);
	}

	@Override
	public int ticksDoIntervalo() {
		return Config.ticks(Config.get().morte_intervalo_segundos);
	}

	/** No sorteio, só gira com pelo menos 3 cores à vista; escolhida por comando, gira sempre. */
	@Override
	public boolean podeGirar(List<ServerPlayer> jogadores, int forcado) {
		if (forcado >= 0) return true;
		int[] contagem = new int[Cor.TODAS.length];
		for (ServerPlayer jogador : jogadores) contarCores(jogador, contagem);
		int cores = 0;
		for (int n : contagem) if (n >= MINIMO_DE_BLOCOS) cores++;
		return cores >= Config.get().morte_minimo_de_cores;
	}

	@Override
	public Sorteio sortear(List<ServerPlayer> jogadores, RandomSource sorte, int forcado) {
		int[] contagem = new int[Cor.TODAS.length];
		for (ServerPlayer jogador : jogadores) contarCores(jogador, contagem);

		List<Cor> cores = disponiveis(contagem, MINIMO_DE_BLOCOS);
		if (cores.size() < 2) cores = disponiveis(contagem, 1);

		if (cores.isEmpty()) {
			// Todas as cores do lugar já saíram: recomeça, mas nunca com a mesma duas vezes seguidas.
			usadas.clear();
			if (ultima != null) usadas.add(ultima);
			cores = disponiveis(contagem, 1);
		}

		if (cores.isEmpty()) cores = new ArrayList<>(List.of(ultima != null ? ultima : Cor.VERDE));
		if (forcado >= 0 && !cores.contains(Cor.TODAS[forcado])) cores.add(Cor.TODAS[forcado]);

		float[] chances = chances(cores, contagem);
		List<Integer> ordem = new ArrayList<>();
		for (int i = 0; i < chances.length; i++) ordem.add(sorte.nextInt(ordem.size() + 1), i);

		float ponto = sorte.nextFloat();
		float soma = 0;
		int escolhida = ordem.getLast();

		for (int i : ordem) {
			soma += chances[i];

			if (ponto < soma) {
				escolhida = i;
				break;
			}
		}

		if (forcado >= 0) escolhida = cores.indexOf(Cor.TODAS[forcado]);

		List<Sorteio.Fatia> fatias = new ArrayList<>();
		float graus = 0;
		float parada = 0;

		for (int i : ordem) {
			float tamanho = chances[i] * 360;
			if (i == escolhida) parada = graus + tamanho * (0.08f + 0.84f * sorte.nextFloat());
			fatias.add(new Sorteio.Fatia(cores.get(i).ordinal(), tamanho));
			graus += tamanho;
		}

		ultima = cores.get(escolhida);
		usadas.add(ultima);
		return new Sorteio(ultima.ordinal(), parada, fatias);
	}

	/** Cores ainda não usadas, da mais comum para a mais rara. */
	private List<Cor> disponiveis(int[] contagem, int minimo) {
		List<Cor> cores = new ArrayList<>();

		for (Cor cor : Cor.TODAS) {
			if (contagem[cor.ordinal()] >= minimo && !usadas.contains(cor)) cores.add(cor);
		}

		cores.sort(Comparator.comparingInt(c -> -contagem[c.ordinal()]));
		return cores.size() > MAXIMO_DE_FATIAS ? new ArrayList<>(cores.subList(0, MAXIMO_DE_FATIAS)) : cores;
	}

	/** A primeira leva 55%; o resto divide pela raiz da quantidade, para as raras ainda aparecerem. */
	private static float[] chances(List<Cor> cores, int[] contagem) {
		float[] chances = new float[cores.size()];

		if (chances.length == 1) {
			chances[0] = 1;
			return chances;
		}

		float soma = 0;

		for (int i = 1; i < chances.length; i++) {
			chances[i] = (float) Math.sqrt(Math.max(1, contagem[cores.get(i).ordinal()]));
			soma += chances[i];
		}

		// Piso de um quarto da média: nenhuma fatia fica fina demais para se ver.
		float piso = soma / (chances.length - 1) * 0.25f;
		float nova = 0;

		for (int i = 1; i < chances.length; i++) {
			chances[i] = Math.max(piso, chances[i]);
			nova += chances[i];
		}

		for (int i = 1; i < chances.length; i++) chances[i] *= (1 - CHANCE_DA_MAIS_COMUM) / nova;
		chances[0] = CHANCE_DA_MAIS_COMUM;
		return chances;
	}

	/** Conta só os blocos à mostra: pedra enterrada não entra na roleta de quem está na planície. */
	private static void contarCores(ServerPlayer jogador, int[] contagem) {
		ServerLevel mundo = jogador.level();
		BlockPos centro = jogador.blockPosition();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		BlockPos.MutableBlockPos vizinho = new BlockPos.MutableBlockPos();

		for (int x = -RAIO; x <= RAIO; x++) {
			for (int z = -RAIO; z <= RAIO; z++) {
				for (int y = -ABAIXO; y <= ACIMA; y++) {
					BlockState estado = mundo.getBlockState(pos.setWithOffset(centro, x, y, z));
					if (estado.isAir()) continue;

					for (Direction lado : Direction.values()) {
						BlockState aoLado = mundo.getBlockState(vizinho.setWithOffset(pos, lado));
						if (aoLado.canOcclude() || aoLado.is(estado.getBlock())) continue;
						for (Cor cor : ClassificadorDeCores.doBloco(estado, mundo, pos)) contagem[cor.ordinal()]++;
						break;
					}
				}
			}
		}
	}

	@Override
	public BlockState tocando(ServerPlayer jogador, int resultado) {
		Cor cor = Cor.TODAS[resultado];
		ServerLevel mundo = jogador.level();

		if (Config.get().liquidos_contam) {
			if (cor == Cor.AZUL && jogador.isInWater()) return Blocks.WATER.defaultBlockState();
			if (cor == Cor.LARANJA && jogador.isInLava()) return Blocks.LAVA.defaultBlockState();
		}

		// Embaixo vale o bloco que sustenta o jogador: pontinha do pé no vizinho não mata.
		if (jogador.onGround()) {
			BlockPos chao = jogador.getOnPos();
			BlockState estado = mundo.getBlockState(chao);
			if (ClassificadorDeCores.doBloco(estado, mundo, chao).contains(cor)) return estado;
		}

		AABB corpo = jogador.getBoundingBox();
		AABB pele = new AABB(corpo.minX - ENCOSTAR, corpo.minY + 0.05, corpo.minZ - ENCOSTAR, corpo.maxX + ENCOSTAR,
				corpo.maxY + ENCOSTAR, corpo.maxZ + ENCOSTAR);
		AABB miolo = corpo.deflate(0.1, 0, 0.1);

		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(pele.minX, pele.minY, pele.minZ),
				BlockPos.containing(pele.maxX, pele.maxY, pele.maxZ))) {
			BlockState estado = mundo.getBlockState(pos);
			if (estado.isAir() || !ClassificadorDeCores.doBloco(estado, mundo, pos).contains(cor)) continue;

			// Sólido: encostar na parede ou no teto. Planta: passar por dentro dela.
			VoxelShape forma = estado.getCollisionShape(mundo, pos);
			AABB alcance = pele;

			if (forma.isEmpty()) {
				forma = estado.getShape(mundo, pos);
				alcance = miolo;
			}

			for (AABB caixa : forma.toAabbs()) {
				if (caixa.move(pos).intersects(alcance)) return estado;
			}
		}

		return null;
	}
}
