package com.nasuke.roletadocaos.jogo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;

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
	private static final ResourceKey<DamageType> TOCOU = ResourceKey.create(Registries.DAMAGE_TYPE, RoletaDoCaos.id("tocou"));
	private static final ResourceKey<DamageType> ESMAGADO = ResourceKey.create(Registries.DAMAGE_TYPE, RoletaDoCaos.id("esmagado"));
	/** Estar no ar por até meio segundo no zero ainda conta o último bloco pisado. */
	private static final int TOLERANCIA_PULO = 10;
	private static final int TICKS_PARA_FIRMAR = 4;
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
	private static Sorteio sorteio = Sorteio.NENHUM;
	/** Bloco proibido em que cada um encostou. */
	private static final Map<UUID, String> culpados = new HashMap<>();
	private static int voltas;
	private static int restam;
	private static int total;
	private static int forcado = -1;
	/** Rodada pedida por comando com escolha: gira uma vez só e para. */
	private static boolean umaVez;
	private static boolean jaGirou;
	/** Palavra que aparece no lugar do nome da cor (Troll Color), ou vazio. */
	private static String palavra = "";
	private static boolean fimSilencioso;

	private Gerenciador() {
	}

	public static void registrar() {
		ServerTickEvents.END_SERVER_TICK.register(Gerenciador::tick);
		ServerLifecycleEvents.SERVER_STARTED.register(servidor -> {
			Ambiente.manterInventario(servidor);
			Ambiente.aplicar(servidor);
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(servidor -> {
			limpar();
			servidor.getPlayerList().getPlayers().forEach(Ambiente::apagar);
		});
		ServerPlayConnectionEvents.JOIN.register((conexao, envio, servidor) -> {
			Ambiente.iluminar(conexao.player);
			enviar(conexao.player);
		});
		ServerPlayConnectionEvents.DISCONNECT.register((conexao, servidor) -> {
			jogadores.remove(conexao.player.getUUID());
			Ambiente.apagar(conexao.player);
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((entidade, fonte) -> {
			// Qualquer morte no meio da rodada é derrota, até a de quem escorregou da ilha.
			if (entidade instanceof ServerPlayer jogador && fase != Fase.INTERVALO && jogadores.containsKey(jogador.getUUID())) {
				if (situacao(jogador) != Situacao.ESMAGADO && situacao(jogador) != Situacao.TOCOU) jogadores.put(jogador.getUUID(), Situacao.PERDEU);
				enviar(jogador);
			}
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((antigo, novo, vivo) -> {
			Ambiente.iluminar(novo);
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

	public static void iniciar(MinecraftServer servidor, Modalidade nova) {
		limpar();
		modalidade = nova;
		modalidade.comecar();
		mudarFase(servidor, Fase.INTERVALO, 1);
	}

	/**
	 * Comando com escolha: espera alguns segundos escondida (nada na tela, nenhum som), gira uma vez,
	 * cai no resultado escolhido e para.
	 *
	 * @param escolhido índice da cor ou do item
	 * @param texto     palavra que aparece no lugar do nome da cor, ou vazio
	 */
	public static void iniciarUmaVez(MinecraftServer servidor, Modalidade nova, int escolhido, String texto) {
		limpar();
		modalidade = nova;
		modalidade.comecar();
		umaVez = true;
		forcado = escolhido;
		palavra = texto == null ? "" : texto;
		mudarFase(servidor, Fase.INTERVALO, Config.ticks(Config.get().espera_comando_segundos));
	}

	public static String palavra() {
		return palavra;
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
		culpados.clear();
		sorteio = Sorteio.NENHUM;
		restam = total = 0;
		forcado = -1;
		umaVez = false;
		jaGirou = false;
		palavra = "";
	}

	public static Fase fase() {
		return fase;
	}

	public static Sorteio sorteio() {
		return sorteio;
	}

	public static Situacao situacao(ServerPlayer jogador) {
		return jogadores.getOrDefault(jogador.getUUID(), Situacao.FORA);
	}

	/** Só para os testes automáticos: define o resultado do próximo giro. */
	public static void forcarProximo(int valor) {
		forcado = valor;
	}

	private static void tick(MinecraftServer servidor) {
		Ambiente.tick(servidor);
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
					mudarFase(servidor, Fase.INTERVALO, modalidade.ticksDoIntervalo());
					return;
				}

				for (ServerPlayer jogador : vivos) {
					if (!modalidade.cumpriu(jogador, resultado)) continue;
					ultimoAcerto.put(jogador.getUUID(), restam);
					if (modalidade.venceNaHora()) mudarSituacao(jogador, Situacao.VENCEU);
				}

				if (participantes(servidor, Situacao.JOGANDO).isEmpty()) {
					mudarFase(servidor, Fase.INTERVALO, modalidade.ticksDoIntervalo());
					return;
				}

				if (restam > 0 && restam % 20 == 0) servidor.getPlayerList().getPlayers().forEach(Gerenciador::enviar);
			}
			case PREPARO, PROIBIDO -> {
				List<ServerPlayer> vivos = participantes(servidor, Situacao.JOGANDO);

				if (fase == Fase.PROIBIDO) {
					for (ServerPlayer jogador : vivos) {
						BlockState culpado = modalidade.tocando(jogador, resultado);
						if (culpado != null) matarPorToque(jogador, culpado);
					}
				}

				if (participantes(servidor, Situacao.JOGANDO).isEmpty()) {
					mudarFase(servidor, Fase.INTERVALO, modalidade.ticksDoIntervalo());
					return;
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
				List<ServerPlayer> prontos = servidor.getPlayerList().getPlayers().stream().filter(Gerenciador::podeJogar).toList();

				if (!modalidade.podeGirar(prontos, forcado)) {
					// Ainda não dá (poucas cores em volta na Roleta da Morte): olha de novo daqui a 1 segundo.
					restam = total = 20;
					return;
				}

				rodada++;
				jaGirou = true;
				sorteio = modalidade.sortear(prontos, SORTE, forcado);
				resultado = sorteio.cor();
				forcado = -1;
				culpados.clear();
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
			case REVELACAO -> {
				if (modalidade.proibida()) mudarFase(servidor, Fase.PREPARO, Config.ticks(config.morte_preparo_segundos));
				else {
					modalidade.valendo(participantes(servidor, Situacao.JOGANDO), resultado);
					mudarFase(servidor, Fase.DESAFIO, modalidade.ticksDoDesafio(resultado));
				}
			}
			case PREPARO -> mudarFase(servidor, Fase.PROIBIDO, modalidade.ticksDoDesafio(resultado));
			case PROIBIDO -> {
				participantes(servidor, Situacao.JOGANDO).forEach(j -> jogadores.put(j.getUUID(), Situacao.VENCEU));
				mudarFase(servidor, Fase.INTERVALO, modalidade.ticksDoIntervalo());
			}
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
				mudarFase(servidor, Fase.INTERVALO, modalidade.ticksDoIntervalo());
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
		List<ServerPlayer> certos = new ArrayList<>(participantes(servidor, Situacao.VENCEU));

		for (ServerPlayer jogador : vivos) {
			boolean pulando = !jogador.onGround() && !jogador.isInWater() && !jogador.isInLava();
			boolean acertou = modalidade.cumpriu(jogador, resultado)
					|| pulando && ultimoAcerto.getOrDefault(jogador.getUUID(), Integer.MAX_VALUE) <= TOLERANCIA_PULO;
			jogadores.put(jogador.getUUID(), acertou ? Situacao.VENCEU : Situacao.PERDEU);
			if (acertou) certos.add(jogador);
			else jogador.closeContainer(); // Nada de baú ou bancada aberta na frente da queda.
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
			int firme = !modalidade.venceNaHora() && modalidade.cumpriu(jogador, resultado) ? pousados.merge(jogador.getUUID(), 1, Integer::sum) : 0;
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
		if (nova == Fase.INTERVALO && umaVez && jaGirou) {
			// A rodada pedida por comando acabou: para em silêncio e espera o próximo comando.
			limpar();
			fimSilencioso = true;
			servidor.getPlayerList().getPlayers().forEach(Gerenciador::enviar);
			fimSilencioso = false;
			return;
		}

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

	private static void matarPorToque(ServerPlayer jogador, BlockState culpado) {
		culpados.put(jogador.getUUID(), BuiltInRegistries.BLOCK.getKey(culpado.getBlock()).toString());
		Component nome = culpado.getBlock().getName();

		matar(jogador, Situacao.TOCOU, new DamageSource(tipo(jogador, TOCOU)) {
			@Override
			public Component getLocalizedDeathMessage(LivingEntity vitima) {
				return Component.translatable("death.attack.roletadocaos.tocou", vitima.getDisplayName(), nome);
			}
		});
	}

	private static Holder<DamageType> tipo(ServerPlayer jogador, ResourceKey<DamageType> dano) {
		return jogador.level().registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(dano);
	}

	private static void matar(ServerPlayer jogador, Situacao situacao, ResourceKey<DamageType> dano) {
		matar(jogador, situacao, new DamageSource(tipo(jogador, dano)));
	}

	private static void matar(ServerPlayer jogador, Situacao situacao, DamageSource fonte) {
		jogadores.put(jogador.getUUID(), situacao);
		ServerLevel mundo = jogador.level();
		jogador.hurtServer(mundo, fonte, Float.MAX_VALUE);
		if (jogador.isAlive()) jogador.kill(mundo);
	}

	private static void enviar(ServerPlayer jogador) {
		if (!ServerPlayNetworking.canSend(jogador, EstadoPayload.TYPE)) return;

		ServerPlayNetworking.send(jogador, new EstadoPayload(modalidade == null ? (fimSilencioso ? "silencio" : "") : modalidade.id(), rodada, fase,
				situacao(jogador), resultado, sorteio.graus(), sorteio.fatias(), culpados.getOrDefault(jogador.getUUID(), ""), voltas, Math.max(0, restam), total,
				palavra));
	}
}
