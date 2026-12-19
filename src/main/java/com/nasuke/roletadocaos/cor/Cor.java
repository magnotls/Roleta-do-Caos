package com.nasuke.roletadocaos.cor;

/** As 12 fatias, na mesma ordem da textura da roleta (sentido horário). */
public enum Cor {
	VERMELHO("VERMELHO", "RED", 0xE02B2B),
	LARANJA("LARANJA", "ORANGE", 0xF5821F),
	AMARELO("AMARELO", "YELLOW", 0xFFD11A),
	VERDE("VERDE", "GREEN", 0x4CAF2A),
	CIANO("CIANO", "CYAN", 0x17BFC4),
	AZUL("AZUL", "BLUE", 0x2450C8),
	ROXO("ROXO", "PURPLE", 0x7A2BB5),
	ROSA("ROSA", "PINK", 0xF472B0),
	MARROM("MARROM", "BROWN", 0x7A4A26),
	CINZA("CINZA", "GRAY", 0x858B90),
	PRETO("PRETO", "BLACK", 0x1B1B20),
	BRANCO("BRANCO", "WHITE", 0xF4F6F7);

	public static final Cor[] TODAS = values();

	public final String pt;
	public final String en;
	public final int rgb;

	Cor(String pt, String en, int rgb) {
		this.pt = pt;
		this.en = en;
		this.rgb = rgb;
	}
}
