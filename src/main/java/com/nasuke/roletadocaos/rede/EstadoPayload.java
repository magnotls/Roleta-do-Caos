package com.nasuke.roletadocaos.rede;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.nasuke.roletadocaos.RoletaDoCaos;
import com.nasuke.roletadocaos.jogo.Fase;
import com.nasuke.roletadocaos.jogo.Situacao;

/**
 * Tudo o que o cliente precisa para desenhar a rodada. O sorteio acontece só no servidor:
 * a animação do cliente sempre termina no {@code resultado} recebido aqui.
 *
 * @param desvio posição do ponteiro dentro da fatia, de -0.5 a 0.5
 */
public record EstadoPayload(String modalidade, int rodada, Fase fase, Situacao situacao, int resultado, float desvio,
		int voltas, int restam, int total) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<EstadoPayload> TYPE = new CustomPacketPayload.Type<>(RoletaDoCaos.id("estado"));

	public static final StreamCodec<RegistryFriendlyByteBuf, EstadoPayload> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeUtf(p.modalidade);
				buf.writeVarInt(p.rodada);
				buf.writeEnum(p.fase);
				buf.writeEnum(p.situacao);
				buf.writeVarInt(p.resultado);
				buf.writeFloat(p.desvio);
				buf.writeVarInt(p.voltas);
				buf.writeVarInt(p.restam);
				buf.writeVarInt(p.total);
			},
			buf -> new EstadoPayload(buf.readUtf(), buf.readVarInt(), buf.readEnum(Fase.class), buf.readEnum(Situacao.class),
					buf.readVarInt(), buf.readFloat(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
