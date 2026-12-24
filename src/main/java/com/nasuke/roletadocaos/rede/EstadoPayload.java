package com.nasuke.roletadocaos.rede;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.nasuke.roletadocaos.RoletaDoCaos;
import com.nasuke.roletadocaos.jogo.Fase;
import com.nasuke.roletadocaos.jogo.Situacao;
import com.nasuke.roletadocaos.jogo.Sorteio;

/**
 * Tudo o que o cliente precisa para desenhar a rodada. O sorteio acontece só no servidor:
 * a animação do cliente sempre termina no {@code resultado} recebido aqui.
 *
 * @param graus   ponto do disco que para no ponteiro
 * @param fatias  fatias da roleta; vazio para as 12 iguais
 * @param culpado id do bloco proibido em que o jogador encostou, ou vazio
 */
public record EstadoPayload(String modalidade, int rodada, Fase fase, Situacao situacao, int resultado, float graus,
		List<Sorteio.Fatia> fatias, String culpado, int voltas, int restam, int total, String palavra) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<EstadoPayload> TYPE = new CustomPacketPayload.Type<>(RoletaDoCaos.id("estado"));

	public static final StreamCodec<RegistryFriendlyByteBuf, EstadoPayload> CODEC = StreamCodec.of(
			(buf, p) -> {
				buf.writeUtf(p.modalidade);
				buf.writeVarInt(p.rodada);
				buf.writeEnum(p.fase);
				buf.writeEnum(p.situacao);
				buf.writeVarInt(p.resultado);
				buf.writeFloat(p.graus);
				buf.writeVarInt(p.fatias.size());

				for (Sorteio.Fatia fatia : p.fatias) {
					buf.writeVarInt(fatia.cor());
					buf.writeFloat(fatia.graus());
				}

				buf.writeUtf(p.culpado);
				buf.writeVarInt(p.voltas);
				buf.writeVarInt(p.restam);
				buf.writeVarInt(p.total);
				buf.writeUtf(p.palavra);
			},
			buf -> new EstadoPayload(buf.readUtf(), buf.readVarInt(), buf.readEnum(Fase.class), buf.readEnum(Situacao.class),
					buf.readVarInt(), buf.readFloat(), lerFatias(buf), buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readUtf()));

	private static List<Sorteio.Fatia> lerFatias(RegistryFriendlyByteBuf buf) {
		int quantas = Math.min(buf.readVarInt(), 12);
		List<Sorteio.Fatia> fatias = new ArrayList<>(quantas);
		for (int i = 0; i < quantas; i++) fatias.add(new Sorteio.Fatia(Math.max(0, buf.readVarInt()), buf.readFloat()));
		return List.copyOf(fatias);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
