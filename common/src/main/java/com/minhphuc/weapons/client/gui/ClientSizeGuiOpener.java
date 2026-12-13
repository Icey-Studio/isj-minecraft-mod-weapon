package com.minhphuc.weapons.client.gui;

import net.minecraft.client.Minecraft;

public final class ClientSizeGuiOpener {
    private ClientSizeGuiOpener() {
    }

    public static void open(int targetEntityId, double currentScale, boolean isGrowMode) {
        Minecraft.getInstance().setScreen(new SizeControlScreen(targetEntityId, currentScale, isGrowMode));
    }
}
