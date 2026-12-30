package com.felipe.pesca;

import com.felipe.pesca.mixin.FishingHookAccessor;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;

public class PescaAuto implements ClientModInitializer {
    private KeyMapping tecla;
    private boolean activo = false;
    private int espera = 0;          // ticks (20 = 1 segundo)
    private boolean lanzar = false;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category categoria = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("pescaauto", "general"));
        tecla = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.pescaauto.toggle", InputConstants.Type.KEYSYM, InputConstants.KEY_R, categoria));
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft client) {
        LocalPlayer player = client.player;
        // Solo funciona en mundos de un jugador
        if (player == null || client.gameMode == null || !client.hasSingleplayerServer()) {
            activo = false;
            return;
        }

        while (tecla.consumeClick()) {
            activo = !activo;
            lanzar = activo && player.fishing == null;
            espera = 0;
            player.sendOverlayMessage(Component.literal("Pesca automática: " + (activo ? "ON" : "OFF")));
        }
        if (!activo) return;

        InteractionHand mano;
        if (player.getMainHandItem().is(Items.FISHING_ROD)) mano = InteractionHand.MAIN_HAND;
        else if (player.getOffhandItem().is(Items.FISHING_ROD)) mano = InteractionHand.OFF_HAND;
        else return;

        if (espera > 0) {
            espera--;
            return;
        }

        if (lanzar) {
            usar(client, player, mano);
            lanzar = false;
            espera = 20;
        } else if (player.fishing != null
                && ((FishingHookAccessor) player.fishing).pescaauto$isBiting()) {
            usar(client, player, mano);   // recoger
            lanzar = true;                // volver a lanzar
            espera = 15;
        }
    }

    private void usar(Minecraft client, LocalPlayer player, InteractionHand mano) {
        client.gameMode.useItem(player, mano);
        player.swing(mano);
    }
}
