package dev.cloakiy.wayworn.mixin;

import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Read access to the key shown in one row of vanilla's key binds list. */
@Mixin(targets = "net.minecraft.client.gui.screens.options.controls.KeyBindsList$KeyEntry")
public interface KeyEntryAccessor {
    @Accessor("key")
    KeyMapping wayworn$key();
}
