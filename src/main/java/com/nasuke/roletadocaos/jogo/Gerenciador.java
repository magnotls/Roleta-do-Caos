package com.nasuke.roletadocaos.jogo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import com.nasuke.roletadocaos.Config;
import com.nasuke.roletadocaos.RoletaDoCaos;
import com.nasuke.roletadocaos.rede.EstadoPayload;

/**
 * Conduz a roleta ativa. Existe no máximo uma por servidor e todos os jogadores conectados
 * participam do mesmo sorteio. Parar, sair ou fechar o mundo devolve os blocos na hora.
 */
public final class Gerenciador {
	public static final ResourceKey<DamageType> DANO = ResourceKey.create(Registries.DAMAGE_TYPE, RoletaDoCaos.id("roleta"));
	private static final ResourceKey<DamageType> ESMAGADO = ResourceKey.create(Registries.DAMAGE_TYPE, RoletaDoCaos.id("esmagado"));
	/** Estar no ar por até meio segundo no zero ainda conta o último bloco pisado. */
	private static final int TOLERANCIA_PULO = 10;
	private static final int TICKS_PARA_FIRMAR = 4;
	private static final String MANTER = "roletadocaos.manter_itens";
	private static final int TICKS_APOS_RENASCER = 40;

	private static final RandomSource SORTE = RandomSource.create();
	private static final Map<UUID, Situacao> jogadores = new HashMap<>();
	/** Último tick em que cada jogador esteve na resposta certa. */
	private static final Map<UUID, Integer> ultimoAcerto = new HashMap<>();
	/** Há quantos ticks seguidos quem caiu está apoiado na cor sorteada. */
	private static final Map<UUID, Integer> pousados = new HashMap<>();
	private static final List<Buraco> buracos = new ArrayList<>();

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
			// Qualquer morte no meio da rodada é derrota, até a de quem escorregou da ilha.
			if (entidade instanceof ServerPlayer jogador && fase != Fase.INTERVALO && jogadores.containsKey(jogador.getUUID())) {
				if (situacao(jogador) != Situacao.ESMAGADO) jogadores.put(jogador.getUUID(), Situacao.PERDEU);
				enviar(jogador);
			}
		});
		ServerPlayerEvents.COPY_FROM.register((antigo, novo, vivo) -> {
			if (vivo || !antigo.entityTags().contains(MANTER)) return;
			novo.getInventory().replaceWith(antigo.getInventory());
			novo.experienceLevel = antigo.experienceLevel;
			novo.experienceProgress = antigo.experienceProgress;
			novo.totalExperience = antigo.totalExperience;
			novo.removeTag(MANTER);
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((antigo, novo, vivo) -> {
			if (vivo) return;
			jogadores.remove(novo.getUUID()); // Fora desta rodada: não é perseguido de novo.
			enviar(novo);

			for (Buraco buraco : buracos) {
				if (buraco.mundo == novo.level() && buraco.contem(novo.blockPosition(), 3)) {
					buraco.tirarDaqui(novo);
					break;
				}
			}
		});
	}

	/** Chamado pelo mixin na hora de derrubar os itens de quem morreu. */
	public static boolean guardarItens(ServerPlayer jogador) {
		if (buracos.isEmpty() || !Config.get().manter_inventario || !jogadores.containsKey(jogador.getUUID())) return false;
		jogador.addTag(MANTER); // Vai junto no arquivo do jogador, se ele sair na tela de morte.
		return true;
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
		buracos.forEach(Buraco::devolverTudo);
		buracos.clear();
		ultimoAcerto.clear();
		pousados.clear();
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

		int passados = total - restam - 1;

		switch (fase) {
			case DESAFIO -> {
				List<ServerPlayer> vivos = participantes(servidor, Situacao.JOGANDO);

				if (vivos.isEmpty()) {
					mudarFase(servidor, Fase.INTERVALO, Config.ticks(Config.get().intervalo_segundos));
					return;
				}

				for (ServerPlayer jogador : vivos) {
					if (modalidade.cumpriu(jogador, resultado)) ultimoAcerto.put(jogador.getUUID(), restam);
				}

				if (restam > 0 && restam % 20 == 0) servidor.getPlayerList().getPlayers().forEach(Gerenciador::enviar);
			}
			case ONDA -> {
				buracos.forEach(b -> b.tickDaOnda(passados));
				engolir(servidor, passados);
			}
			case ABERTO -> engolir(servidor, Integer.MAX_VALUE);
			case VOLTA -> {
				buracos.forEach(b -> b.tickDaVolta(passados));
				fecharEmCima(servidor);
			}
			default -> { }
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
				ultimoAcerto.clear();
		pousados.clear();

				for (ServerPlayer jogador : servidor.getPlayerList().getPlayers()) {
					if (podeJogar(jogador)) jogadores.put(jogador.getUUID(), Situacao.JOGANDO);
				}

				mudarFase(servidor, Fase.GIRO, Config.ticks(config.giro_segundos));
			}
			case GIRO -> mudarFase(servidor, Fase.REVELACAO, Config.ticks(config.revelacao_segundos));
			case REVELACAO -> mudarFase(servidor, Fase.DESAFIO, modalidade.ticksDoDesafio());
			case DESAFIO -> mudarFase(servidor, Fase.ONDA, abrirBuracos(servidor));
			case ONDA -> mudarFase(servidor, Fase.ABERTO, Config.ticks(config.buraco_segundos));
			case ABERTO -> {
				// Quem errou e nem aterrissou na cor não passa daqui.
				participantes(servidor, Situacao.PERDEU).forEach(j -> matar(j, Situacao.PERDEU, DANO));
				mudarFase(servidor, Fase.VOLTA, Buraco.TICKS_VOLTA);
			}
			case VOLTA -> {
				buracos.forEach(Buraco::devolverTudo);
				buracos.clear();
				mudarFase(servidor, Fase.INTERVALO, Config.ticks(config.intervalo_segundos));
			}
			case PARADA -> { }
		}
	}

	private static List<ServerPlayer> participantes(MinecraftServer servidor, Situacao situacao) {
		return servidor.getPlayerList().getPlayers().stream().filter(j -> podeJogar(j) && situacao(j) == situacao).toList();
	}

	/** O zero: decide quem acertou e prepara um buraco para cada um. Devolve a duração da onda. */
	private static int abrirBuracos(MinecraftServer servidor) {
		List<ServerPlayer> vivos = participantes(servidor, Situacao.JOGANDO);
		List<ServerPlayer> certos = new ArrayList<>();

		for (ServerPlayer jogador : vivos) {
			boolean pulando = !jogador.onGround() && !jogador.isInWater() && !jogador.isInLava();
			boolean acertou = modalidade.cumpriu(jogador, resultado)
					|| pulando && ultimoAcerto.getOrDefault(jogador.getUUID(), Integer.MAX_VALUE) <= TOLERANCIA_PULO;
			jogadores.put(jogador.getUUID(), acertou ? Situacao.VENCEU : Situacao.PERDEU);
			if (acertou) certos.add(jogador);
		}

		Set<Long> protegidos = Buraco.apoios(certos);
		int duracao = 20;

		for (ServerPlayer jogador : vivos) {
			Buraco buraco = new Buraco(jogador, Config.get().buraco_tamanho, modalidade, resultado, protegidos);
			buracos.add(buraco);
			duracao = Math.max(duracao, buraco.duracaoDaOnda());
		}

		return duracao;
	}

	private static void engolir(MinecraftServer servidor, int tick) {
		for (ServerPlayer jogador : participantes(servidor, Situacao.VENCEU)) {
			// Escorregou da ilha: agora está na mesma situação de quem errou.
			if (buracos.stream().anyMatch(b -> b.caiuDentro(jogador))) mudarSituacao(jogador, Situacao.PERDEU);
		}

		for (ServerPlayer jogador : participantes(servidor, Situacao.PERDEU)) {
			// Só vale depois de firmar os pés: o dano da queda chega um tique depois do toque.
			int firme = modalidade.cumpriu(jogador, resultado) ? pousados.merge(jogador.getUUID(), 1, Integer::sum) : 0;
			if (firme == 0) pousados.remove(jogador.getUUID());
			if (firme >= TICKS_PARA_FIRMAR) mudarSituacao(jogador, Situacao.QUASE);
		}

		for (ServerPlayer jogador : participantes(servidor, Situacao.PERDEU)) {
			buracos.stream().filter(b -> b.mundo == jogador.level()).findFirst().ifPresent(b -> b.perseguir(jogador, tick));
		}

		for (ServerPlayer jogador : servidor.getPlayerList().getPlayers().toArray(ServerPlayer[]::new)) {
			if (podeJogar(jogador) && jogadores.containsKey(jogador.getUUID()) && jogador.getY() < jogador.level().getMinY() - 24) {
				matar(jogador, Situacao.PERDEU, DANO);
			}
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

	/** O mundo voltando: esmaga quem errou e ainda está no caminho; os outros são levados para cima. */
	private static void fecharEmCima(MinecraftServer servidor) {
		for (ServerPlayer jogador : servidor.getPlayerList().getPlayers().toArray(ServerPlayer[]::new)) {
			if (!podeJogar(jogador)) continue;

			if (situacao(jogador) != Situacao.QUASE) {
				buracos.forEach(b -> b.desenterrar(jogador));
			} else if (buracos.stream().anyMatch(b -> b.soterrado(jogador))) {
				matar(jogador, Situacao.ESMAGADO, ESMAGADO);
			}
		}
	}

	private static void mudarSituacao(ServerPlayer jogador, Situacao nova) {
		jogadores.put(jogador.getUUID(), nova);
		enviar(jogador);
	}

	private static void matar(ServerPlayer jogador, Situacao situacao, ResourceKey<DamageType> dano) {
		jogadores.put(jogador.getUUID(), situacao);
		ServerLevel mundo = jogador.level();
		jogador.hurtServer(mundo, new DamageSource(mundo.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(dano)),
				Float.MAX_VALUE);
		if (jogador.isAlive()) jogador.kill(mundo);
	}

	private static void enviar(ServerPlayer jogador) {
		if (!ServerPlayNetworking.canSend(jogador, EstadoPayload.TYPE)) return;

		ServerPlayNetworking.send(jogador, new EstadoPayload(modalidade == null ? "" : modalidade.id(), rodada, fase,
				situacao(jogador), resultado, desvio, voltas, Math.max(0, restam), total));
	}
}
