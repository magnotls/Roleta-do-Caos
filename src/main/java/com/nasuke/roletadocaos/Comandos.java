package com.nasuke.roletadocaos;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import com.nasuke.roletadocaos.cor.Cor;
import com.nasuke.roletadocaos.jogo.Gerenciador;
import com.nasuke.roletadocaos.jogo.Modalidade;
import com.nasuke.roletadocaos.jogo.RoletaDeItens;
import com.nasuke.roletadocaos.jogo.RoletaTroll;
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
						}).then(Commands.argument("cor", StringArgumentType.word()).suggests(Comandos::sugerirCores)
								.executes(c -> umaVezComCor(c, RoletaDasCores.INSTANCIA, ""))))
						.then(Commands.literal("morte").executes(c -> {
							Gerenciador.iniciar(c.getSource().getServer(), RoletaDaMorte.INSTANCIA);
							c.getSource().sendSuccess(() -> Component.literal("§6[Roleta do Caos]§r Roleta da Morte ligada! §7/ Death Wheel on!"), false);
							return 1;
						}).then(Commands.argument("cor", StringArgumentType.word()).suggests(Comandos::sugerirCores)
								.executes(c -> umaVezComCor(c, RoletaDaMorte.INSTANCIA, ""))))
						.then(Commands.literal("troll").executes(c -> {
							Gerenciador.iniciar(c.getSource().getServer(), RoletaTroll.INSTANCIA);
							c.getSource().sendSuccess(() -> Component.literal("§6[Roleta do Caos]§r Troll Color ligada! §7/ Troll Color on!"), false);
							return 1;
						}))
						// /roleta cor <cor> [palavra]: uma rodada da Troll Color que cai nessa cor, mostrando a palavra.
						.then(Commands.literal("cor").then(Commands.argument("cor", StringArgumentType.word()).suggests(Comandos::sugerirCores)
								.executes(c -> umaVezComCor(c, RoletaTroll.INSTANCIA, ""))
								.then(Commands.argument("palavra", StringArgumentType.greedyString())
										.executes(c -> umaVezComCor(c, RoletaTroll.INSTANCIA, StringArgumentType.getString(c, "palavra"))))))
						.then(Commands.literal("blocos").executes(c -> {
							Gerenciador.iniciar(c.getSource().getServer(), RoletaDosBlocos.INSTANCIA);
							c.getSource().sendSuccess(() -> Component.literal("§6[Roleta do Caos]§r Roleta dos Blocos ligada! §7/ Block Wheel on!"), false);
							return 1;
						}).then(Commands.argument("item", StringArgumentType.greedyString())
								.suggests((c, b) -> SharedSuggestionProvider.suggest(RoletaDosBlocos.INSTANCIA.nomes(), b))
								.executes(c -> umaVezComItem(c, RoletaDosBlocos.INSTANCIA))))
						.then(Commands.literal("crafting").executes(c -> {
							Gerenciador.iniciar(c.getSource().getServer(), RoletaDeCrafting.INSTANCIA);
							c.getSource().sendSuccess(() -> Component.literal("§6[Roleta do Caos]§r Roleta de Crafting ligada! §7/ Crafting Wheel on!"), false);
							return 1;
						}).then(Commands.argument("item", StringArgumentType.greedyString())
								.suggests((c, b) -> SharedSuggestionProvider.suggest(RoletaDeCrafting.INSTANCIA.nomes(), b))
								.executes(c -> umaVezComItem(c, RoletaDeCrafting.INSTANCIA))))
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

	private static CompletableFuture<Suggestions> sugerirCores(CommandContext<CommandSourceStack> c, SuggestionsBuilder b) {
		return SharedSuggestionProvider.suggest(Arrays.stream(Cor.TODAS).map(cor -> cor.pt.toLowerCase(Locale.ROOT)).toList(), b);
	}

	private static String simples(String s) {
		return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).trim();
	}

	/** Cor pelo nome em português ou inglês, sem ligar para acentos e maiúsculas. */
	private static Cor cor(String nome) {
		String n = simples(nome);
		for (Cor cor : Cor.TODAS) if (simples(cor.pt).equals(n) || simples(cor.en).equals(n)) return cor;
		return null;
	}

	/** Comando com escolha: sem mensagem nenhuma (para não aparecer na gravação), espera e gira uma vez. */
	private static int umaVezComCor(CommandContext<CommandSourceStack> c, Modalidade modalidade, String palavra) {
		Cor escolhida = cor(StringArgumentType.getString(c, "cor"));

		if (escolhida == null) {
			c.getSource().sendFailure(Component.literal("§6[Roleta do Caos]§r Cor desconhecida. Use: "
					+ String.join(", ", Arrays.stream(Cor.TODAS).map(cor -> cor.pt.toLowerCase(Locale.ROOT)).toList())));
			return 0;
		}

		Gerenciador.iniciarUmaVez(c.getSource().getServer(), modalidade, escolhida.ordinal(), palavra.trim().toUpperCase(Locale.ROOT));
		return 1;
	}

	private static int umaVezComItem(CommandContext<CommandSourceStack> c, RoletaDeItens<?> roleta) {
		String nome = StringArgumentType.getString(c, "item");
		int indice = roleta.indice(nome);

		if (indice < 0) {
			c.getSource().sendFailure(Component.literal("§6[Roleta do Caos]§r Não achei \"" + nome + "\" na roleta. Aperte Tab para ver a lista."));
			return 0;
		}

		Gerenciador.iniciarUmaVez(c.getSource().getServer(), (Modalidade) roleta, indice, "");
		return 1;
	}

	/** O dono do mundo sempre pode, mesmo sem cheats; em servidores, só operadores. */
	private static boolean podeControlar(CommandSourceStack fonte) {
		if (fonte.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) return true;
		ServerPlayer jogador = fonte.getPlayer();
		return jogador != null && fonte.getServer() != null && fonte.getServer().isSingleplayerOwner(jogador.nameAndId());
	}
}
