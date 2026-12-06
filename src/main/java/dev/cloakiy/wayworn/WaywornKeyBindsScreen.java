// SPDX-License-Identifier: LicenseRef-Wayworn
// Copyright (c) 2026 Cloaki (https://cloaki.de). See LICENSE and NOTICE.md.

package dev.cloakiy.wayworn;

import dev.cloakiy.wayworn.mixin.KeyBindsScreenAccessor;
import dev.cloakiy.wayworn.mixin.KeyEntryAccessor;
import java.util.List;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;

/**
 * Vanilla's key binds screen, opened already scrolled to the Wayworn keys. Changing a key
 * there works like for every other key and is saved by the game in options.txt.
 */
public class WaywornKeyBindsScreen extends KeyBindsScreen {
    public WaywornKeyBindsScreen(Screen parent, Options options) {
        super(parent, options);
    }

    @Override
    protected void init() {
        super.init();
        KeyBindsList list = ((KeyBindsScreenAccessor) this).wayworn$list();
        if (list == null) return;
        List<KeyBindsList.Entry> entries = list.children();
        for (int i = 0; i < entries.size(); i++) {
            // Vanilla sorts keys by name inside a category, so look for the first row of the
            // category, not for one particular key. The row above it is the heading.
            if (entries.get(i) instanceof KeyEntryAccessor entry
                    && entry.wayworn$key().getCategory() == Wayworn.category()) {
                int row = Math.max(0, i - 1);
                list.setScrollAmount(list.scrollAmount() + list.getRowTop(row) - list.getY() - 4);
                return;
            }
        }
    }
}
