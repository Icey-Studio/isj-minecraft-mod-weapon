package com.minhphuc.weapons.client.gui;

import net.minecraft.client.Minecraft;

public final class ClientTakamuraOpener {
    private ClientTakamuraOpener() {}

    public static void open(int entityId, int mastery) {
        Minecraft.getInstance().setScreen(new TakamuraInteractScreen(entityId, mastery));
    }
}
