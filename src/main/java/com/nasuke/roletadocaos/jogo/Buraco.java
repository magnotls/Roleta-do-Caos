package com.nasuke.roletadocaos.jogo;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import it.unimi.dsi.fastutil.longs.LongArrayList;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * A área que some em volta de um jogador e depois volta igual.
 *
 * <p>Cada bloco é guardado (com o conteúdo, se for baú) no instante em que é apagado. As trocas são
 * feitas sem avisar os vizinhos: por isso areia não despenca, água não invade e nada dropa.
 */
final class Buraco {
	private static final int SILENCIOSO = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS
			| Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS | Block.UPDATE_SKIP_ON_PLACE;

	/** Ticks para sumir o que está acima do jogador (árvores, morros). */
	private static final int TICKS_ACIMA = 10;
	/** Atraso entre um anel e o seguinte, da borda para o centro. */
	private static final float TICKS_POR_ANEL = 3;
	static final int TICKS_VOLTA = 50;

	private record Guardado(long pos, BlockState estado, CompoundTag dados) {
	}

	final ServerLevel mundo;
	private final Modalidade modalidade;
	private final int resultado;
	private final Set<Long> protegidos;
	private final int minX;
	private final int minZ;
	private final int lado;
	/** Posições a apagar em cada tick da onda. */
	private final List<LongArrayList> onda = new ArrayList<>();
	private final int tickDoCentro;
	private final int chao;
	private final List<Guardado> guardados = new ArrayList<>();
	private List<List<Guardado>> volta;

	/** @param protegidos blocos que seguram quem acertou; nunca somem */
	Buraco(ServerPlayer jogador, int lado, Modalidade modalidade, int resultado, Set<Long> protegidos) {
		this.mundo = jogador.level();
		this.modalidade = modalidade;
		this.resultado = resultado;
		this.protegidos = protegidos;
		this.lado = lado;

		BlockPos centro = jogador.blockPosition();
		minX = centro.getX() - lado / 2;
		minZ = centro.getZ() - lado / 2;
		chao = centro.getY() - 1;
		int fundo = mundo.getMinY();
		int raio = lado / 2;
		int topo = chao;

		for (int x = minX; x < minX + lado; x++) {
			for (int z = minZ; z < minZ + lado; z++) topo = Math.max(topo, mundo.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1);
		}

		tickDoCentro = TICKS_ACIMA + Math.round(raio * TICKS_POR_ANEL * Math.min(1, 8f / raio));
		float porAnel = (tickDoCentro - TICKS_ACIMA) / (float) raio;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

		for (int x = minX; x < minX + lado; x++) {
			for (int z = minZ; z < minZ + lado; z++) {
				int anel = Math.min(raio, Math.max(Math.abs(x - centro.getX()), Math.abs(z - centro.getZ())));
				float atraso = (raio - anel) * porAnel;

				for (int y = topo; y >= fundo; y--) {
					if (mundo.getBlockState(pos.set(x, y, z)).isAir()) continue;
					float t;

					if (y > chao) {
						t = TICKS_ACIMA * (topo - y) / (float) (topo - chao);
					} else {
						// Raiz quadrada: a onda acelera como uma queda e fica sempre à frente de quem cai.
						t = TICKS_ACIMA + atraso + 3f * (float) Math.sqrt(chao - y);
					}

					agendar((int) t, pos.asLong());
				}
			}
		}
	}

	private void agendar(int tick, long pos) {
		while (onda.size() <= tick) onda.add(new LongArrayList());
		onda.get(tick).add(pos);
	}

	int duracaoDaOnda() {
		return Math.max(onda.size(), tickDoCentro) + 5;
	}

	void tickDaOnda(int tick) {
		if (tick >= onda.size()) return;
		LongArrayList lista = onda.get(tick);
		int cadaQuantos = Math.max(1, lista.size() / 10);

		for (int i = 0; i < lista.size(); i++) apagar(lista.getLong(i), i % cadaQuantos == 0);
		lista.clear();
	}

	/**
	 * Quem errou não escapa correndo: o chão some embaixo dele até fora da área. A cor sorteada nunca some.
	 */
	void perseguir(ServerPlayer jogador, int tick) {
		BlockPos pe = jogador.blockPosition();
		if (tick < tickDoCentro && contem(pe, 0)) return;
		int profundidade = 8 + (int) (4 * Math.max(0, -jogador.getDeltaMovement().y));
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

		for (int y = pe.getY(); y >= Math.max(mundo.getMinY(), pe.getY() - profundidade); y--) {
			for (int x = -2; x <= 2; x++) {
				for (int z = -2; z <= 2; z++) apagar(pos.set(pe.getX() + x, y, pe.getZ() + z).asLong(), false);
			}
		}
	}

	private void apagar(long onde, boolean comParticula) {
		if (protegidos.contains(onde)) return;
		BlockPos pos = BlockPos.of(onde);
		BlockState estado = mundo.getBlockState(pos);
		if (estado.isAir() || modalidade.fica(estado, mundo, pos, resultado)) return;

		BlockEntity entidade = estado.hasBlockEntity() ? mundo.getBlockEntity(pos) : null;
		guardados.add(new Guardado(onde, estado, entidade == null ? null : entidade.saveWithFullMetadata(mundo.registryAccess())));
		mundo.setBlock(pos, Blocks.AIR.defaultBlockState(), SILENCIOSO, 0);

		if (comParticula) {
			mundo.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, estado), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
					6, 0.3, 0.3, 0.3, 0.05);
		}
	}

	boolean contem(BlockPos pos, int folga) {
		return pos.getX() >= minX - folga && pos.getX() < minX + lado + folga
				&& pos.getZ() >= minZ - folga && pos.getZ() < minZ + lado + folga;
	}

	/** Verdadeiro para quem despencou para dentro do buraco. */
	boolean caiuDentro(ServerPlayer jogador) {
		return jogador.level() == mundo && contem(jogador.blockPosition(), 0) && jogador.getY() < chao - 1.5;
	}

	/** Verdadeiro quando algum bloco ocupa o corpo do jogador. */
	boolean soterrado(ServerPlayer jogador) {
		return jogador.level() == mundo && contem(jogador.blockPosition(), 3)
				&& !mundo.noCollision(jogador, jogador.getBoundingBox().deflate(0.1));
	}

	/** Leva para a beirada quem renascer dentro do buraco. */
	void tirarDaqui(ServerPlayer jogador) {
		int meio = lado / 2;
		int[][] beiradas = {{-5, meio}, {lado + 4, meio}, {meio, -5}, {meio, lado + 4}};
		BlockPos melhor = null;

		for (int[] b : beiradas) {
			int x = minX + b[0];
			int z = minZ + b[1];
			mundo.getChunk(x >> 4, z >> 4);
			BlockPos pos = new BlockPos(x, mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
			if (melhor == null || pos.getY() > melhor.getY()) melhor = pos;
		}

		jogador.teleportTo(melhor.getX() + 0.5, melhor.getY(), melhor.getZ() + 0.5);
	}

	void tickDaVolta(int tick) {
		if (volta == null) prepararVolta();
		if (tick < volta.size()) volta.get(tick).forEach(this::devolver);
	}

	private void prepararVolta() {
		volta = new ArrayList<>();
		for (int i = 0; i < TICKS_VOLTA; i++) volta.add(new ArrayList<>());
		int menor = Integer.MAX_VALUE;
		int maior = Integer.MIN_VALUE;

		for (Guardado g : guardados) {
			menor = Math.min(menor, BlockPos.getY(g.pos));
			maior = Math.max(maior, BlockPos.getY(g.pos));
		}

		for (Guardado g : guardados) {
			volta.get((BlockPos.getY(g.pos) - menor) * (TICKS_VOLTA - 1) / Math.max(1, maior - menor)).add(g);
		}

		guardados.clear();
	}

	/** Devolve de uma vez tudo o que ainda falta (parar, sair do mundo, fim da volta). */
	void devolverTudo() {
		if (volta == null) prepararVolta();
		for (int i = 0; i < volta.size(); i++) volta.get(i).forEach(this::devolver);
		mundo.getPlayers(j -> j.isAlive()).forEach(this::desenterrar);
	}

	private void devolver(Guardado g) {
		// Idempotente: repetir a volta de um bloco que já voltou não muda nada.
		BlockPos pos = BlockPos.of(g.pos);
		if (mundo.getBlockState(pos) == g.estado && g.dados == null) return;
		mundo.setBlock(pos, g.estado, SILENCIOSO, 0);

		if (g.dados != null) {
			BlockEntity entidade = BlockEntity.loadStatic(pos, g.estado, g.dados, mundo.registryAccess());
			if (entidade != null) mundo.setBlockEntity(entidade);
		}
	}

	/** Sobe quem ficou dentro de um bloco que voltou. */
	void desenterrar(ServerPlayer jogador) {
		if (jogador.level() != mundo || jogador.isSpectator() || !contem(jogador.blockPosition(), 3)) return;
		double y = Math.max(jogador.getY(), mundo.getMinY());
		if (y == jogador.getY() && mundo.noCollision(jogador)) return;

		while (y < mundo.getMaxY() && !mundo.noCollision(jogador, jogador.getBoundingBox().move(0, y - jogador.getY(), 0))) y = Math.floor(y) + 1;
		jogador.teleportTo(jogador.getX(), y, jogador.getZ());
		jogador.setDeltaMovement(0, 0, 0);
		jogador.resetFallDistance();
	}

	static Set<Long> apoios(Iterable<ServerPlayer> jogadores) {
		Set<Long> apoios = new HashSet<>();

		for (ServerPlayer j : jogadores) {
			apoios.add(j.getOnPos().asLong());
			apoios.add(j.blockPosition().asLong());
			apoios.add(j.blockPosition().below().asLong());
		}

		return apoios;
	}
}
