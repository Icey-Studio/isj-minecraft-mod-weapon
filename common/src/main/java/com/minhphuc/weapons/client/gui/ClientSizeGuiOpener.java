package com.minhphuc.weapons.client.gui;

import net.minecraft.client.Minecraft;

public final class ClientSizeGuiOpener {
    private ClientSizeGuiOpener() {
    }

    public static void open(double currentScale) {
        Minecraft.getInstance().setScreen(new SizeControlScreen(currentScale));
    }
}
