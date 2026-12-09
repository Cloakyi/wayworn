// SPDX-License-Identifier: LicenseRef-Cloaki
// Copyright (c) 2026 Cloaki (https://cloaki.de). See LICENSE and NOTICE.md.

package dev.cloakiy.wayworn;

import dev.cloakiy.wayworn.compat.Screens;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** Settings screen, opened from Mod Menu or with the settings key. Two columns like vanilla's options. */
public class WaywornScreen extends Screen {
    private static final int COLUMN = 150;
    private static final int FULL = COLUMN * 2 + 10;

    private final @Nullable Screen parent;
    private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
    private @Nullable PercentSlider glowStrength;
    private @Nullable PercentSlider glowColour;

    public WaywornScreen(@Nullable Screen parent) {
        super(Component.translatable("wayworn.settings.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        layout.addTitleHeader(title, font);
        GridLayout grid = new GridLayout().columnSpacing(10).rowSpacing(4);
        GridLayout.RowHelper rows = grid.createRowHelper(2);

        rows.addChild(heading("wayworn.settings.section.look"), 2);
        rows.addChild(toggle("visible", Settings.visible, value -> Settings.visible = value));
        rows.addChild(toggle("glowing", Settings.glowing, value -> {
            Settings.glowing = value;
            updateGlowSliders();
        }));
        rows.addChild(CycleButton.<Integer>builder(i -> Component.literal(Settings.profiles[i].name()), Settings.profile)
                .withValues(List.of(0, 1, 2))
                .withTooltip(value -> Tooltip.create(Component.translatable("wayworn.settings.profile.tooltip")))
                .create(0, 0, COLUMN, 20, Component.translatable("wayworn.settings.profile"), (button, value) -> {
                    Settings.profile = value;
                    Settings.save();
                }));
        int radius = Settings.nearestRadius(Settings.radius);
        rows.addChild(CycleButton.<Integer>builder(r -> Component.translatable("wayworn.settings.radius.value", r), radius)
                .withValues(Settings.RADII)
                .withTooltip(value -> Tooltip.create(Component.translatable("wayworn.settings.radius.tooltip")))
                .create(0, 0, COLUMN, 20, Component.translatable("wayworn.settings.radius"), (button, value) -> {
                    Settings.radius = value;
                    Settings.save();
                }));

        glowStrength = rows.addChild(new PercentSlider("glow_strength", Settings.glowStrength, 10, 300,
                value -> Settings.glowStrength = value));
        glowColour = rows.addChild(new PercentSlider("glow_colour", Settings.glowColour, 0, 100,
                value -> Settings.glowColour = value));
        updateGlowSliders();

        rows.addChild(heading("wayworn.settings.section.memory"), 2, grid.newCellSettings().paddingTop(6));
        rows.addChild(toggle("recording", Settings.recording, value -> Settings.recording = value));
        rows.addChild(Button.builder(Component.translatable("wayworn.settings.forget"), button -> confirmForget())
                .width(COLUMN)
                .tooltip(Tooltip.create(Component.translatable("wayworn.settings.forget.tooltip")))
                .build());
        rows.addChild(heading("wayworn.settings.section.keys"), 2, grid.newCellSettings().paddingTop(6));
        rows.addChild(new StringWidget(FULL, 9, Component.translatable("wayworn.settings.keys",
                        Wayworn.toggleGlow.getTranslatedKeyMessage(), Wayworn.toggleVisible.getTranslatedKeyMessage(),
                        Wayworn.nextProfile.getTranslatedKeyMessage()).withStyle(ChatFormatting.GRAY), font), 2);
        rows.addChild(Button.builder(Component.translatable("wayworn.settings.keybinds"),
                        button -> Screens.open(minecraft, new WaywornKeyBindsScreen(this, minecraft.options)))
                .width(FULL)
                .tooltip(Tooltip.create(Component.translatable("wayworn.settings.keybinds.tooltip")))
                .build(), 2);

        layout.addToContents(grid);
        layout.addToFooter(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).width(200).build());
        layout.visitWidgets(this::addRenderableWidget);
        repositionElements();
    }

    /** The glow sliders only do something in glow mode, so they are greyed out without it. */
    private void updateGlowSliders() {
        if (glowStrength != null) glowStrength.active = Settings.glowing;
        if (glowColour != null) glowColour.active = Settings.glowing;
    }

    private void confirmForget() {
        Screens.open(minecraft, new ConfirmScreen(confirmed -> {
            if (confirmed) Wayworn.forgetHere();
            Screens.open(minecraft, this);
        }, Component.translatable("wayworn.settings.forget.title"), Component.translatable("wayworn.settings.forget.question")));
    }

    private CycleButton<Boolean> toggle(String key, boolean value, java.util.function.Consumer<Boolean> setter) {
        return CycleButton.onOffBuilder(value)
                .withTooltip(v -> Tooltip.create(Component.translatable("wayworn.settings." + key + ".tooltip")))
                .create(0, 0, COLUMN, 20, Component.translatable("wayworn.settings." + key), (button, v) -> {
                    setter.accept(v);
                    Settings.save();
                });
    }

    private StringWidget heading(String key) {
        return new StringWidget(FULL, 9, Component.translatable(key).withStyle(ChatFormatting.GRAY), font);
    }

    /** Slider for a whole percent value in steps of 5, saved when the screen closes. */
    private static final class PercentSlider extends AbstractSliderButton {
        private final String key;
        private final int min;
        private final int max;
        private final IntConsumer setter;

        PercentSlider(String key, int current, int min, int max, IntConsumer setter) {
            super(0, 0, COLUMN, 20, Component.empty(), (double) (Math.clamp(current, min, max) - min) / (max - min));
            this.key = key;
            this.min = min;
            this.max = max;
            this.setter = setter;
            setTooltip(Tooltip.create(Component.translatable("wayworn.settings." + key + ".tooltip")));
            updateMessage();
        }

        private int percent() {
            int raw = (int) Math.round(min + value * (max - min));
            return Math.clamp(Math.round(raw / 5f) * 5, min, max);
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable("wayworn.settings.percent",
                    Component.translatable("wayworn.settings." + key), percent()));
        }

        @Override
        protected void applyValue() {
            setter.accept(percent());
        }
    }

    @Override
    public void removed() {
        // Sliders change the settings on every step, so they are written once here.
        Settings.save();
    }

    @Override
    protected void repositionElements() {
        layout.arrangeElements();
    }

    @Override
    public void onClose() {
        Screens.open(minecraft, parent);
    }
}
