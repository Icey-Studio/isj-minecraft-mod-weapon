package com.minhphuc.weapons.client.gui;

import net.minecraft.client.Minecraft;

public final class ClientDragonWishOpener {
    private ClientDragonWishOpener() {
    }

    public static void open(int dragonEntityId, boolean isSuper, int wishesLeft) {
        Minecraft.getInstance().setScreen(new DragonWishScreen(dragonEntityId, isSuper, wishesLeft));
    }
}
