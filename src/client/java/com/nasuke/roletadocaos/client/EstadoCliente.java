package com.nasuke.roletadocaos.client;

import com.nasuke.roletadocaos.jogo.Fase;
import com.nasuke.roletadocaos.jogo.Situacao;
import com.nasuke.roletadocaos.rede.EstadoPayload;

/** Última situação recebida do servidor e o relógio local que anima entre uma mensagem e outra. */
final class EstadoCliente {
	static EstadoPayload atual;
	/** Ticks desde o começo da fase atual. */
	static int passados;
	/** Ticks desde que a situação do jogador mudou (para as animações de vitória). */
	static int desdeSituacao;
	static float anguloInicial;
	static float anguloFinal;

	private EstadoCliente() {
	}

	static void limpar() {
		atual = null;
		passados = 0;
	}

	static void receber(EstadoPayload novo) {
		EstadoPayload antes = atual;

		if (novo.fase() == Fase.PARADA) {
			// Rodada pedida por comando: acaba em silêncio.
			if (antes != null && !novo.modalidade().equals("silencio")) Sons.PARAR.tocar();
			limpar();
			return;
		}

		int recebidos = novo.total() - novo.restam();
		boolean mesmaFase = antes != null && antes.fase() == novo.fase() && antes.rodada() == novo.rodada();

		// Na mesma fase, só corrige o relógio se ele tiver se afastado do servidor.
		if (!mesmaFase || Math.abs(recebidos - passados) > 3) passados = recebidos;

		if (antes == null || antes.situacao() != novo.situacao() || antes.rodada() != novo.rodada()) {
			desdeSituacao = 0;
			if (novo.situacao() == Situacao.VENCEU && Tema.de(novo, "crafting")) Sons.VITORIA.tocar();
			if (novo.situacao() == Situacao.QUASE) Sons.REVELAR.tocar(1.25f, 1);
			if (novo.situacao() == Situacao.ESMAGADO || novo.situacao() == Situacao.TOCOU) Sons.DERROTA.tocar(0.8f, 1);
		}

		atual = novo;
		if (mesmaFase) return;

		switch (novo.fase()) {
			case GIRO -> {
				// O ponto sorteado do disco para no ponteiro. Sempre gira no sentido horário.
				float alvo = -novo.graus();
				if (!novo.fatias().isEmpty()) DiscoDinamico.preparar(novo);
				anguloInicial = modulo(anguloFinal);
				anguloFinal = anguloInicial + 360f * novo.voltas() + modulo(alvo - anguloInicial);
				TelaDaRoleta.novoGiro();
				Sons.GIRAR.tocar();
			}
			case REVELACAO -> Sons.REVELAR.tocar();
			case PROIBIDO -> Sons.PROIBIDO.tocar();
			case ONDA -> {
				Sons.ONDA.tocar();
				if (novo.situacao() == Situacao.PERDEU) Sons.DERROTA.tocar();
			}
			case ABERTO -> {
				if (novo.situacao() == Situacao.VENCEU && !Tema.de(novo, "crafting")) Sons.VITORIA.tocar();
			}
			case VOLTA -> Sons.VOLTAR.tocar();
			case INTERVALO -> {
				if (novo.situacao() == Situacao.QUASE || morte() && novo.situacao() == Situacao.VENCEU) Sons.VITORIA.tocar();
			}
			default -> { }
		}
	}

	static boolean morte() {
		return atual != null && atual.modalidade().equals("morte");
	}

	static float modulo(float graus) {
		return ((graus % 360f) + 360f) % 360f;
	}

	static void tick() {
		if (atual == null) return;
		passados++;
		desdeSituacao++;

		if (atual.fase() == Fase.DESAFIO && atual.situacao() == Situacao.JOGANDO
				|| atual.fase() == Fase.PREPARO && atual.situacao() == Situacao.JOGANDO
				|| atual.fase() == Fase.PROIBIDO && atual.situacao() == Situacao.JOGANDO
				|| atual.fase() == Fase.ABERTO && atual.situacao() == Situacao.QUASE) {
			int restam = atual.total() - passados;

			if (restam > 0 && restam % 20 == 0) {
				int segundos = restam / 20;
				if (segundos <= 5 && atual.fase() != Fase.PROIBIDO) Sons.URGENTE.tocar(1 + (5 - segundos) * 0.07f, 1);
				else if (segundos <= 10) Sons.RELOGIO.tocar();
			}
		}
	}
}
