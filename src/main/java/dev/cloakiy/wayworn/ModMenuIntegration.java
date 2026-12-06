// SPDX-License-Identifier: LicenseRef-Wayworn
// Copyright (c) 2026 Cloaki (https://cloaki.de). See LICENSE and NOTICE.md.

package dev.cloakiy.wayworn;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/** Adds the settings button to Wayworn's entry in Mod Menu. Only loaded when Mod Menu is installed. */
public class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return WaywornScreen::new;
    }
}
