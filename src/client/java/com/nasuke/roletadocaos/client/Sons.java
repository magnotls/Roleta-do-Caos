package com.nasuke.roletadocaos.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;

import com.nasuke.roletadocaos.Config;
import com.nasuke.roletadocaos.RoletaDoCaos;

/** Sons do mod. Os de interface e os de efeito têm volumes separados na configuração. */
public enum Sons {
	PASSAR(true), CLICAR(true), TIQUE(true), RELOGIO(true), PARAR(true),
	GIRAR(false), REVELAR(false), URGENTE(false), VITORIA(false), DERROTA(false), ONDA(false), VOLTAR(false), PROIBIDO(false);

	private final boolean deInterface;
	private final SoundEvent evento;

	Sons(boolean deInterface) {
		this.deInterface = deInterface;
		this.evento = SoundEvent.createVariableRangeEvent(RoletaDoCaos.id(name().toLowerCase(java.util.Locale.ROOT)));
	}

	public void tocar(float tom, float volume) {
		float v = volume * (float) (deInterface ? Config.get().volume_interface : Config.get().volume_efeitos);
		if (v > 0.01f) Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(evento, tom, v));
	}

	public void tocar() {
		tocar(1, 1);
	}
}
