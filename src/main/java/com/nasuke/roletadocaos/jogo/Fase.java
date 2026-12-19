package com.nasuke.roletadocaos.jogo;

public enum Fase {
	PARADA, GIRO, REVELACAO, DESAFIO,
	/** O tempo zerou: as camadas somem de cima para baixo. */
	ONDA,
	/** Só restou a cor sorteada. */
	ABERTO,
	/** O mundo se reconstrói da bedrock para cima. */
	VOLTA,
	INTERVALO
}
