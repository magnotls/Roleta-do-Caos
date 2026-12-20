package com.nasuke.roletadocaos.jogo;

/** Dificuldade de um desafio: define o tempo e a cor da fatia. */
public enum Nivel {
	FACIL("FÁCIL", "EASY", 0x3F9A45),
	MEDIO("MÉDIO", "MEDIUM", 0xDDA321),
	DIFICIL("DIFÍCIL", "HARD", 0xC93A3A);

	public final String pt;
	public final String en;
	public final int rgb;

	Nivel(String pt, String en, int rgb) {
		this.pt = pt;
		this.en = en;
		this.rgb = rgb;
	}
}
