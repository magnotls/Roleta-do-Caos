package com.nasuke.roletadocaos.jogo;

public enum Fase {
	PARADA, GIRO, REVELACAO, DESAFIO,
	/** Roleta da Morte: alguns segundos para sair de cima da cor. */
	PREPARO,
	/** Roleta da Morte: encostou na cor, morreu. */
	PROIBIDO,
	/** O tempo zerou: as camadas somem de cima para baixo. */
	ONDA,
	/** Só restou a cor sorteada. */
	ABERTO,
	/** O mundo se reconstrói da bedrock para cima. */
	VOLTA,
	INTERVALO
}
