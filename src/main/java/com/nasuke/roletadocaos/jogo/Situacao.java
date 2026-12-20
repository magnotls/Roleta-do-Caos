package com.nasuke.roletadocaos.jogo;

/** Como cada jogador está na rodada. */
public enum Situacao {
	/** Espectador ou entrou no meio da rodada. */
	FORA, JOGANDO, VENCEU,
	/** Não estava na cor no zero (ou caiu da ilha) e ainda está caindo, ou já morreu. */
	PERDEU,
	/** Errou, mas aterrissou vivo em um bloco da cor. Ainda precisa escapar da volta do mundo. */
	QUASE,
	/** O mundo voltou por cima dele. */
	ESMAGADO,
	/** Encostou na cor proibida. */
	TOCOU
}
