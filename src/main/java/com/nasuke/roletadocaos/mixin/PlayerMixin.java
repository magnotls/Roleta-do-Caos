package com.nasuke.roletadocaos.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import com.nasuke.roletadocaos.jogo.Gerenciador;

/** Quem cai no buraco da roleta não perde os itens. */
@Mixin(Player.class)
public abstract class PlayerMixin {
	@Inject(method = "dropEquipment", at = @At("HEAD"), cancellable = true)
	private void roletadocaos$guardar(ServerLevel mundo, CallbackInfo ci) {
		if ((Object) this instanceof ServerPlayer jogador && Gerenciador.guardarItens(jogador)) ci.cancel();
	}
}
