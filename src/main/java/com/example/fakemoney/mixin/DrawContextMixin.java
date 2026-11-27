package com.example.fakemoney.mixin;

import com.example.fakemoney.FakeMoneyMod;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(DrawContext.class)
public abstract class DrawContextMixin {

    /** Text version of drawText. Purely visual. */
    @ModifyVariable(
        method = "drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;IIIZ)I",
        at = @At("HEAD"),
        argsOnly = true,
        ordinal = 0,
        require = 0
    )
    private Text fakemoney$fixText(Text original) {
        return FakeMoneyMod.fixText(original);
    }

    /** OrderedText version of drawText. Purely visual. */
    @ModifyVariable(
        method = "drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/OrderedText;IIIZ)I",
        at = @At("HEAD"),
        argsOnly = true,
        ordinal = 0,
        require = 0
    )
    private OrderedText fakemoney$fixOrdered(OrderedText original) {
        return FakeMoneyMod.fixOrdered(original);
    }
}
