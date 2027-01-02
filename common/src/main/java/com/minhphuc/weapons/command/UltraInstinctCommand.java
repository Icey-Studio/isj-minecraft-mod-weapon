package com.minhphuc.weapons.command;

import com.minhphuc.weapons.content.dbs.UltraInstinctManager;
import com.mojang.brigadier.CommandDispatcher;
import dev.architectury.event.events.common.CommandRegistrationEvent;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Lệnh /ultrainstinct: mở khóa, bật/tắt hoặc kiểm tra trạng thái Bản Năng Vô Cực cho người chơi.
 */
public final class UltraInstinctCommand {

    private UltraInstinctCommand() {
    }

    public static void register() {
        CommandRegistrationEvent.EVENT.register((dispatcher, registryAccess, selection) -> registerCommands(dispatcher));
    }

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        var root = Commands.literal("ultrainstinct")
                .requires(src -> src.hasPermission(2))
                .executes(ctx -> unlockFor(ctx.getSource(), ctx.getSource().getPlayerOrException()));

        root.then(Commands.literal("unlock")
                .executes(ctx -> unlockFor(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                .then(Commands.argument("target", EntityArgument.player())
                        .executes(ctx -> unlockFor(ctx.getSource(), EntityArgument.getPlayer(ctx, "target")))));

        root.then(Commands.literal("toggle")
                .executes(ctx -> toggleFor(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                .then(Commands.argument("target", EntityArgument.player())
                        .executes(ctx -> toggleFor(ctx.getSource(), EntityArgument.getPlayer(ctx, "target")))));

        root.then(Commands.literal("on")
                .executes(ctx -> setFor(ctx.getSource(), ctx.getSource().getPlayerOrException(), true))
                .then(Commands.argument("target", EntityArgument.player())
                        .executes(ctx -> setFor(ctx.getSource(), EntityArgument.getPlayer(ctx, "target"), true))));

        root.then(Commands.literal("off")
                .executes(ctx -> setFor(ctx.getSource(), ctx.getSource().getPlayerOrException(), false))
                .then(Commands.argument("target", EntityArgument.player())
                        .executes(ctx -> setFor(ctx.getSource(), EntityArgument.getPlayer(ctx, "target"), false))));

        root.then(Commands.literal("status")
                .executes(ctx -> statusFor(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                .then(Commands.argument("target", EntityArgument.player())
                        .executes(ctx -> statusFor(ctx.getSource(), EntityArgument.getPlayer(ctx, "target")))));

        dispatcher.register(root);
    }

    private static int unlockFor(CommandSourceStack src, ServerPlayer target) {
        UltraInstinctManager.unlock(target);
        src.sendSuccess(() -> Component.literal("§b[Ultra Instinct] §fĐã mở khóa & kích hoạt Bản Năng Vô Cực cho §e" + target.getScoreboardName()), true);
        return 1;
    }

    private static int toggleFor(CommandSourceStack src, ServerPlayer target) {
        UltraInstinctManager.toggle(target);
        boolean active = UltraInstinctManager.isActive(target);
        src.sendSuccess(() -> Component.literal("§b[Ultra Instinct] §e" + target.getScoreboardName() + " §f-> " + (active ? "§aĐANG BẬT" : "§7ĐÃ TẮT")), true);
        return 1;
    }

    private static int setFor(CommandSourceStack src, ServerPlayer target, boolean active) {
        if (active && !UltraInstinctManager.isUnlocked(target)) {
            UltraInstinctManager.unlock(target);
        } else {
            UltraInstinctManager.setActive(target, active);
        }
        src.sendSuccess(() -> Component.literal("§b[Ultra Instinct] §e" + target.getScoreboardName() + " §f-> " + (active ? "§aĐANG BẬT" : "§7ĐÃ TẮT")), true);
        return 1;
    }

    private static int statusFor(CommandSourceStack src, ServerPlayer target) {
        boolean unlocked = UltraInstinctManager.isUnlocked(target);
        boolean active = UltraInstinctManager.isActive(target);
        src.sendSuccess(() -> Component.literal("§b[Ultra Instinct] §e" + target.getScoreboardName()
                + " §7| Mở khóa: " + (unlocked ? "§aCó" : "§cChưa")
                + " §7| Trạng thái: " + (active ? "§aĐANG BẬT" : "§7ĐÃ TẮT")), false);
        return 1;
    }
}
