package com.example.fakemoney;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.text.Text;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Client-side only. Changes the money amount shown on YOUR screen.
 * Nothing is sent to the server and your real balance is not affected.
 *
 * Commands:
 *   /fakemoney set <amount>   e.g. /fakemoney set 1.5M   or   /fakemoney set 250000
 *   /fakemoney reset          show the real amount again
 */
public class FakeMoneyMod implements ClientModInitializer {

    /** null = disabled (show real money). Otherwise the text to show after the "$". */
    public static volatile String fakeAmount = null;

    /** Matches amounts like $1,234  $1.5M  $20K  $3.2B */
    public static final Pattern MONEY = Pattern.compile("\\$\\s?[0-9][0-9,]*(?:\\.[0-9]+)?\\s?[KkMmBbTt]?");

    /** Returns the segment with its money amount swapped, or the original if nothing matched. */
    public static String replaceMoney(String segment) {
        String fake = fakeAmount;
        if (fake == null) return segment;
        Matcher m = MONEY.matcher(segment);
        if (!m.find()) return segment;
        return m.replaceFirst(Matcher.quoteReplacement("$" + fake));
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
                    })));
        });
    }
}
