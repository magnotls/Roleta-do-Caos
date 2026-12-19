package com.nasuke.roletadocaos.jogo;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import com.nasuke.roletadocaos.Config;
import com.nasuke.roletadocaos.RoletaDoCaos;
import com.nasuke.roletadocaos.rede.EstadoPayload;

/**
 * Conduz a roleta ativa. Existe no máximo uma por servidor e todos os jogadores conectados
 * participam do mesmo sorteio. Nada é salvo no mundo: parar, sair ou fechar limpa tudo.
 */
public final class Gerenciador {
	public static final ResourceKey<DamageType> DANO = ResourceKey.create(Registries.DAMAGE_TYPE, RoletaDoCaos.id("roleta"));
	private static final int TICKS_CASTIGO = 30;
	private static final int TICKS_APOS_RENASCER = 40;

	private static final RandomSource SORTE = RandomSource.create();
	private static final Map<UUID, Situacao> jogadores = new HashMap<>();

	private static Modalidade modalidade;
	private static Fase fase = Fase.PARADA;
	private static int rodada;
	private static int resultado;
	private static float desvio;
	private static int voltas;
	private static int restam;
	private static int total;
	private static int forcado = -1;

	private Gerenciador() {
	}

	public static void registrar() {
		ServerTickEvents.END_SERVER_TICK.register(Gerenciador::tick);
		ServerLifecycleEvents.SERVER_STOPPING.register(servidor -> limpar());
		ServerPlayConnectionEvents.JOIN.register((conexao, envio, servidor) -> enviar(conexao.player));
		ServerPlayConnectionEvents.DISCONNECT.register((conexao, servidor) -> jogadores.remove(conexao.player.getUUID()));
		ServerLivingEntityEvents.AFTER_DEATH.register((entidade, fonte) -> {
			// Morreu de outra coisa no meio da rodada: também perdeu.
			if (entidade instanceof ServerPlayer jogador && jogadores.get(jogador.getUUID()) == Situacao.JOGANDO) {
				jogadores.put(jogador.getUUID(), Situacao.PERDEU);
				enviar(jogador);
			}
		});
	}

	public static void iniciar(MinecraftServer servidor, Modalidade nova) {
		limpar();
		modalidade = nova;
		mudarFase(servidor, Fase.INTERVALO, 1);
	}

	/** @return falso se não havia roleta ativa */
	public static boolean parar(MinecraftServer servidor) {
		boolean havia = modalidade != null;
		limpar();
		servidor.getPlayerList().getPlayers().forEach(Gerenciador::enviar);
		return havia;
	}

	private static void limpar() {
		modalidade = null;
		fase = Fase.PARADA;
		jogadores.clear();
		restam = total = 0;
		forcado = -1;
	}

	public static Fase fase() {
		return fase;
	}

	public static Situacao situacao(ServerPlayer jogador) {
		return jogadores.getOrDefault(jogador.getUUID(), Situacao.FORA);
	}

	/** Só para os testes automáticos: define o resultado do próximo giro. */
	public static void forcarProximo(int valor) {
		forcado = valor;
	}

	private static void tick(MinecraftServer servidor) {
		if (modalidade == null) return;

		if (fase == Fase.INTERVALO && servidor.getPlayerList().getPlayers().stream().noneMatch(Gerenciador::podeJogar)) {
			// Todo mundo na tela de morte: espera renascer e dá um respiro antes do próximo giro.
			restam = Math.max(restam, TICKS_APOS_RENASCER);
			return;
		}

		restam--;

		if (fase == Fase.DESAFIO) {
			verificarVencedores(servidor);

			if (!jogadores.containsValue(Situacao.JOGANDO)) {
				mudarFase(servidor, Fase.RESULTADO, Config.ticks(Config.get().resultado_segundos));
				return;
			}

			if (restam > 0 && restam % 20 == 0) servidor.getPlayerList().getPlayers().forEach(Gerenciador::enviar);
		}

		if (restam <= 0) avancar(servidor);
	}

	private static void avancar(MinecraftServer servidor) {
		Config config = Config.get();

		switch (fase) {
			case INTERVALO -> {
				rodada++;
				resultado = forcado >= 0 ? forcado : modalidade.sortear(SORTE);
				forcado = -1;
				desvio = SORTE.nextFloat() * 0.84f - 0.42f;
				voltas = 5 + SORTE.nextInt(3);
				jogadores.clear();

				for (ServerPlayer jogador : servidor.getPlayerList().getPlayers()) {
					if (podeJogar(jogador)) jogadores.put(jogador.getUUID(), Situacao.JOGANDO);
				}

				mudarFase(servidor, Fase.GIRO, Config.ticks(config.giro_segundos));
			}
			case GIRO -> mudarFase(servidor, Fase.REVELACAO, Config.ticks(config.revelacao_segundos));
			case REVELACAO -> mudarFase(servidor, Fase.DESAFIO, modalidade.ticksDoDesafio());
			case DESAFIO -> mudarFase(servidor, Fase.CASTIGO, TICKS_CASTIGO);
			case CASTIGO -> {
				castigar(servidor);
				mudarFase(servidor, Fase.RESULTADO, Config.ticks(config.resultado_segundos));
			}
			case RESULTADO -> mudarFase(servidor, Fase.INTERVALO, Config.ticks(config.intervalo_segundos));
			case PARADA -> { }
		}
	}

	private static void mudarFase(MinecraftServer servidor, Fase nova, int ticks) {
		fase = nova;
		restam = total = ticks;
		servidor.getPlayerList().getPlayers().forEach(Gerenciador::enviar);
	}

	private static boolean podeJogar(ServerPlayer jogador) {
		return jogador.isAlive() && !jogador.isSpectator();
	}

	private static void verificarVencedores(MinecraftServer servidor) {
		for (ServerPlayer jogador : servidor.getPlayerList().getPlayers()) {
			if (situacao(jogador) != Situacao.JOGANDO || !podeJogar(jogador) || !modalidade.cumpriu(jogador, resultado)) continue;

			jogadores.put(jogador.getUUID(), Situacao.VENCEU);
			jogador.level().sendParticles(ParticleTypes.TOTEM_OF_UNDYING, jogador.getX(), jogador.getY() + 1, jogador.getZ(),
					60, 0.4, 0.8, 0.4, 0.4);
			enviar(jogador);
		}
	}

	private static void castigar(MinecraftServer servidor) {
		for (ServerPlayer jogador : servidor.getPlayerList().getPlayers().toArray(ServerPlayer[]::new)) {
			if (situacao(jogador) != Situacao.JOGANDO) continue;

			jogadores.put(jogador.getUUID(), Situacao.PERDEU);
			if (!podeJogar(jogador)) continue;

			ServerLevel mundo = jogador.level();
			LightningBolt raio = EntityTypes.LIGHTNING_BOLT.create(mundo, EntitySpawnReason.EVENT);

			if (raio != null) {
				raio.setVisualOnly(true); // Só luz e trovão: não queima nem quebra nada.
				raio.setPos(jogador.getX(), jogador.getY(), jogador.getZ());
				mundo.addFreshEntity(raio);
			}

			mundo.sendParticles(ParticleTypes.LARGE_SMOKE, jogador.getX(), jogador.getY() + 1, jogador.getZ(), 40, 0.3, 0.6, 0.3, 0.05);
			jogador.hurtServer(mundo, new DamageSource(mundo.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DANO)),
					Float.MAX_VALUE);
			if (jogador.isAlive()) jogador.kill(mundo);
		}
	}

	private static void enviar(ServerPlayer jogador) {
		if (!ServerPlayNetworking.canSend(jogador, EstadoPayload.TYPE)) return;

		ServerPlayNetworking.send(jogador, new EstadoPayload(modalidade == null ? "" : modalidade.id(), rodada, fase,
				situacao(jogador), resultado, desvio, voltas, Math.max(0, restam), total));
	}
}
