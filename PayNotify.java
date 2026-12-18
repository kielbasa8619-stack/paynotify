package com.example.paynotify;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.toast.SystemToast;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public class PayNotify implements ClientModInitializer {
    // Group 1 = sender, group 2 = amount. Edit in config/paynotify.properties if the server's wording differs.
    private static final String DEFAULT_PATTERN = "(\\w{3,16}) (?:paid|sent) you \\$?([\\d,.]+\\s?[KkMmBbTt]?)";

    private static Pattern pattern;
    private static boolean debug = false;
    private static boolean sound = true;
    private static boolean toast = true;
    private static boolean actionbar = true;

    @Override
    public void onInitializeClient() {
        loadConfig();

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) handle(message.getString());
        });
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, ts) -> handle(message.getString()));

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> registerCommands(dispatcher));
    }

    private static void handle(String raw) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (debug && mc.player != null) {
            mc.player.sendMessage(Text.literal("[PayNotify debug] " + raw), false);
        }
        Matcher m = pattern.matcher(raw);
        if (m.find()) {
            String sender = m.group(1);
            String amount = m.groupCount() >= 2 ? m.group(2) : "?";
            notifyUser(sender, amount);
        }
    }

    private static void notifyUser(String sender, String amount) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (sound) {
            mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f));
        }
        if (toast) {
            SystemToast.add(mc.getToastManager(), SystemToast.Type.PERIODIC_NOTIFICATION,
                    Text.literal("Payment received"), Text.literal(sender + " paid you $" + amount));
        }
        if (actionbar) {
            mc.inGameHud.setOverlayMessage(Text.literal("\u00a7a+ $" + amount + " \u00a77from \u00a7f" + sender), false);
        }
    }

    private static void registerCommands(CommandDispatcher<FabricClientCommandSource> d) {
        d.register(literal("paynotify")
                .then(literal("test").executes(ctx -> {
                    notifyUser("TestPlayer", "1,000");
                    return 1;
                }))
                .then(literal("debug").executes(ctx -> {
                    debug = !debug;
                    ctx.getSource().sendFeedback(Text.literal("PayNotify debug: " + (debug ? "ON (all chat echoed)" : "OFF")));
                    return 1;
                }))
                .then(literal("reload").executes(ctx -> {
                    loadConfig();
                    ctx.getSource().sendFeedback(Text.literal("PayNotify config reloaded."));
                    return 1;
                })));
    }

    private static void loadConfig() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("paynotify.properties");
        Properties p = new Properties();
        p.setProperty("pattern", DEFAULT_PATTERN);
        p.setProperty("sound", "true");
        p.setProperty("toast", "true");
        p.setProperty("actionbar", "true");
        try {
            if (Files.exists(file)) {
                try (Reader r = Files.newBufferedReader(file)) { p.load(r); }
            } else {
                try (Writer w = Files.newBufferedWriter(file)) {
                    p.store(w, "Pay Notify config. 'pattern' is a Java regex: group 1 = sender, group 2 = amount.");
                }
            }
        } catch (IOException ignored) {}
        try {
            pattern = Pattern.compile(p.getProperty("pattern", DEFAULT_PATTERN));
        } catch (Exception e) {
            pattern = Pattern.compile(DEFAULT_PATTERN);
        }
        sound = Boolean.parseBoolean(p.getProperty("sound", "true"));
        toast = Boolean.parseBoolean(p.getProperty("toast", "true"));
        actionbar = Boolean.parseBoolean(p.getProperty("actionbar", "true"));
    }
}
