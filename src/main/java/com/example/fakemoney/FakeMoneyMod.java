package com.example.fakemoney;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.MutableText;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Client-side only. Changes the money amount shown on YOUR screen.
 * Nothing is sent to the server and your real balance is not affected.
 *
 * Commands:
 *   /fakemoney set <amount>   e.g. /fakemoney set 1.5M   or   /fakemoney set 250000
 *   /fakemoney reset          show the real amount again
 *   /fakemoney debug          print the text lines the game draws (for troubleshooting)
 */
public class FakeMoneyMod implements ClientModInitializer {

    /** null = disabled (show real money). Otherwise the text to show after the "$". */
    public static volatile String fakeAmount = null;

    public static volatile boolean debug = false;
    private static final Set<String> SEEN = new HashSet<>();

    /** A whole line that is just: $ then an amount, like "$ 3.4K" or "$1,234,567". */
    private static final Pattern LINE = Pattern.compile(
        "^(\\s*\\$\\s*)([0-9][0-9,]*(?:\\.[0-9]+)?\\s?[KkMmBbTt]?)(\\s*)$");

    /** Returns a rewritten line, or null if this line should be left alone. */
    private static Text rewrite(OrderedText ordered) {
        if (fakeAmount == null && !debug) return null;

        StringBuilder sb = new StringBuilder();
        List<Style> styles = new ArrayList<>();
        ordered.accept((index, style, codePoint) -> {
            sb.append(codePoint > 0xFFFF ? '?' : (char) codePoint);
            styles.add(style);
            return true;
        });
        String s = sb.toString();

        if (debug) debugLog(s);

        String fake = fakeAmount;
        if (fake == null) return null;

        Matcher m = LINE.matcher(s);
        if (!m.matches()) return null;

        int numStart = m.start(2);
        int numEnd = m.end(2);

        MutableText out = Text.empty();
        for (int i = 0; i < numStart; i++) {
            out.append(Text.literal(String.valueOf(s.charAt(i))).setStyle(styles.get(i)));
        }
        out.append(Text.literal(fake).setStyle(styles.get(numStart)));
        for (int i = numEnd; i < s.length(); i++) {
            out.append(Text.literal(String.valueOf(s.charAt(i))).setStyle(styles.get(i)));
        }
        return out;
    }

    public static Text fixText(Text original) {
        if (original == null) return null;
        Text r = rewrite(original.asOrderedText());
        return r != null ? r : original;
    }

    public static OrderedText fixOrdered(OrderedText original) {
        if (original == null) return null;
        Text r = rewrite(original);
        return r != null ? r.asOrderedText() : original;
    }

    private static void debugLog(String s) {
        if (s.startsWith("DBG")) return;
        boolean hasDigit = false;
        for (int i = 0; i < s.length(); i++) {
            if (Character.isDigit(s.charAt(i))) { hasDigit = true; break; }
        }
        if (!hasDigit) return;
        if (SEEN.size() >= 40 || !SEEN.add(s)) return;

        StringBuilder esc = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c < 32 || c > 126) esc.append(String.format("\\u%04x", (int) c));
            else esc.append(c);
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            mc.player.sendMessage(Text.literal("DBG [" + esc + "]"), false);
        }
    }

    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommandManager.literal("fakemoney")
                .then(ClientCommandManager.literal("set")
                    .then(ClientCommandManager.argument("amount", StringArgumentType.word())
                        .executes(ctx -> {
                            String amount = StringArgumentType.getString(ctx, "amount").replace("$", "");
                            fakeAmount = amount;
                            ctx.getSource().sendFeedback(Text.literal("Displayed money set to $" + amount + " (client-side only)"));
                            return 1;
                        })))
                .then(ClientCommandManager.literal("reset")
                    .executes(ctx -> {
                        fakeAmount = null;
                        ctx.getSource().sendFeedback(Text.literal("Showing real money again"));
                        return 1;
                    }))
                .then(ClientCommandManager.literal("debug")
                    .executes(ctx -> {
                        debug = !debug;
                        SEEN.clear();
                        ctx.getSource().sendFeedback(Text.literal("Debug " + (debug ? "ON" : "OFF")));
                        return 1;
                    })));
        });
    }
}
