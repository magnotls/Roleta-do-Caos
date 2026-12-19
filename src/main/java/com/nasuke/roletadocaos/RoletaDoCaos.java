package com.nasuke.roletadocaos;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.resources.Identifier;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

import com.nasuke.roletadocaos.jogo.Gerenciador;
import com.nasuke.roletadocaos.rede.EstadoPayload;

public class RoletaDoCaos implements ModInitializer {
	public static final String ID = "roletadocaos";
	public static final Logger LOG = LoggerFactory.getLogger("Roleta do Caos");

	public static Identifier id(String caminho) {
		return Identifier.fromNamespaceAndPath(ID, caminho);
	}

	@Override
	public void onInitialize() {
		Config.carregar();
		PayloadTypeRegistry.clientboundPlay().register(EstadoPayload.TYPE, EstadoPayload.CODEC);
		Gerenciador.registrar();
		Comandos.registrar();
	}
}
