package com.example.fakemoney.mixin;

import com.example.fakemoney.FakeMoneyMod;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(DrawContext.class)
public abstract class DrawContextMixin {

    /**
     * Swaps the money amount in any drawn line that mentions "money"
     * (e.g. the scoreboard sidebar). Purely visual.
     */
    @ModifyVariable(
        method = "drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;IIIZ)I",
        at = @At("HEAD"),
        argsOnly = true,
        ordinal = 0
    )
    private Text fakemoney$replaceMoney(Text original) {
        if (FakeMoneyMod.fakeAmount == null || original == null) return original;

        String full = original.getString();
        if (!full.toLowerCase().contains("money")) return original;

        MutableText rebuilt = Text.empty();
        boolean[] changed = {false};
        original.visit((style, segment) -> {
            String replaced = FakeMoneyMod.replaceMoney(segment);
            if (!replaced.equals(segment)) changed[0] = true;
            rebuilt.append(Text.literal(replaced).setStyle(style));
            return java.util.Optional.empty();
        }, net.minecraft.text.Style.EMPTY);

        return changed[0] ? rebuilt : original;
    }
}
