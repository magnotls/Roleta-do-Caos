package com.nasuke.roletadocaos;

import com.mojang.brigadier.arguments.IntegerArgumentType;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import com.nasuke.roletadocaos.jogo.Gerenciador;
import com.nasuke.roletadocaos.jogo.RoletaDaMorte;
import com.nasuke.roletadocaos.jogo.RoletaDasCores;
import com.nasuke.roletadocaos.jogo.RoletaDeCrafting;
import com.nasuke.roletadocaos.jogo.RoletaDosBlocos;

public final class Comandos {
	private Comandos() {
	}

	public static void registrar() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registros, ambiente) -> dispatcher.register(
				Commands.literal("roleta").requires(Comandos::podeControlar)
						.then(Commands.literal("cores").executes(c -> {
							Gerenciador.iniciar(c.getSource().getServer(), RoletaDasCores.INSTANCIA);
							c.getSource().sendSuccess(() -> Component.literal("§6[Roleta do Caos]§r Roleta das Cores ligada! §7/ Color Wheel on!"), false);
							return 1;
						}))
						.then(Commands.literal("morte").executes(c -> {
							Gerenciador.iniciar(c.getSource().getServer(), RoletaDaMorte.INSTANCIA);
							c.getSource().sendSuccess(() -> Component.literal("§6[Roleta do Caos]§r Roleta da Morte ligada! §7/ Death Wheel on!"), false);
							return 1;
						}))
						.then(Commands.literal("blocos").executes(c -> {
							Gerenciador.iniciar(c.getSource().getServer(), RoletaDosBlocos.INSTANCIA);
							c.getSource().sendSuccess(() -> Component.literal("§6[Roleta do Caos]§r Roleta dos Blocos ligada! §7/ Block Wheel on!"), false);
							return 1;
						}))
						.then(Commands.literal("crafting").executes(c -> {
							Gerenciador.iniciar(c.getSource().getServer(), RoletaDeCrafting.INSTANCIA);
							c.getSource().sendSuccess(() -> Component.literal("§6[Roleta do Caos]§r Roleta de Crafting ligada! §7/ Crafting Wheel on!"), false);
							return 1;
						}))
						.then(Commands.literal("stop").executes(c -> {
							boolean havia = Gerenciador.parar(c.getSource().getServer());
							c.getSource().sendSuccess(() -> Component.literal("§6[Roleta do Caos]§r " + (havia
									? "Roleta parada. §7/ Wheel stopped."
									: "Nenhuma roleta ligada. §7/ No wheel is running.")), false);
							return havia ? 1 : 0;
						}))
						.then(Commands.literal("tamanho").then(Commands.argument("blocos", IntegerArgumentType.integer(4, 48)).executes(c -> {
							int blocos = IntegerArgumentType.getInteger(c, "blocos");
							Config.get().buraco_tamanho = blocos;
							Config.salvar();
							c.getSource().sendSuccess(() -> Component.literal("§6[Roleta do Caos]§r Buraco de " + blocos + "x" + blocos
									+ " no próximo giro. §7/ Hole size set."), false);
							return 1;
						})))));
	}

	/** O dono do mundo sempre pode, mesmo sem cheats; em servidores, só operadores. */
	private static boolean podeControlar(CommandSourceStack fonte) {
		if (fonte.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) return true;
		ServerPlayer jogador = fonte.getPlayer();
		return jogador != null && fonte.getServer() != null && fonte.getServer().isSingleplayerOwner(jogador.nameAndId());
	}
}
