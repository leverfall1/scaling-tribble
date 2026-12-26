package com.killstreak.config;

import com.killstreak.audio.KillstreakSound;
import com.killstreak.hud.KillstreakHud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.nio.file.Path;

public class KillstreakConfigScreen extends Screen {
    private final Screen parent;
    private final KillstreakConfig cfg = KillstreakConfig.get();

    private EditBox titleFormatField;
    private EditBox subtitleFormatField;
    private EditBox streakFormatField;
    private EditBox titleColorField;
    private EditBox subtitleColorField;
    private EditBox streakColorField;
    private EditBox titleScaleField;
    private EditBox subtitleScaleField;
    private EditBox yOffsetField;
    private EditBox stayMsField;
    private EditBox soundSourceField;
    private EditBox soundVolumeField;
    private EditBox timeoutField;

    private long previewStartMs = 0L;

    public KillstreakConfigScreen(Screen parent) {
        super(Component.translatable("killstreak.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int colW = 150;
        int gap = 12;
        int leftX = this.width / 2 - colW - gap / 2;
        int rightX = this.width / 2 + gap / 2;
        int y = 26;
        int rowH = 30;

        addRenderableWidget(Button.builder(toggleText("killstreak.enabled", cfg.enabled), btn -> {
            cfg.enabled = !cfg.enabled;
            btn.setMessage(toggleText("killstreak.enabled", cfg.enabled));
        }).bounds(leftX, y, colW, 18).build());

        addRenderableWidget(Button.builder(
                Component.translatable("killstreak.target_mode").append(": ").append(Component.translatable(cfg.targetMode.getTranslationKey())),
                btn -> {
                    cfg.targetMode = cfg.targetMode.next();
                    btn.setMessage(Component.translatable("killstreak.target_mode").append(": ").append(Component.translatable(cfg.targetMode.getTranslationKey())));
                }).bounds(rightX, y, colW, 18).build());
        y += 24;

        titleFormatField = addField(leftX, y + 9, colW, cfg.titleFormat, 64);
        subtitleFormatField = addField(rightX, y + 9, colW, cfg.subtitleFormat, 64);
        y += rowH;

        addRenderableWidget(Button.builder(toggleText("killstreak.show_streak", cfg.showStreakLine), btn -> {
            cfg.showStreakLine = !cfg.showStreakLine;
            btn.setMessage(toggleText("killstreak.show_streak", cfg.showStreakLine));
        }).bounds(leftX, y + 9, colW, 18).build());
        streakFormatField = addField(rightX, y + 9, colW, cfg.streakFormat, 64);
        y += rowH;

        titleColorField = addField(leftX, y + 9, colW - 22, cfg.titleColor, 16);
        subtitleColorField = addField(rightX, y + 9, colW - 22, cfg.subtitleColor, 16);
        y += rowH;

        streakColorField = addField(leftX, y + 9, colW - 22, cfg.streakColor, 16);
        addRenderableWidget(Button.builder(toggleText("killstreak.shadow", cfg.shadow), btn -> {
            cfg.shadow = !cfg.shadow;
            btn.setMessage(toggleText("killstreak.shadow", cfg.shadow));
        }).bounds(rightX, y + 9, colW, 18).build());
        y += rowH;

        titleScaleField = addField(leftX, y + 9, colW, String.valueOf(cfg.titleScale), 8);
        subtitleScaleField = addField(rightX, y + 9, colW, String.valueOf(cfg.subtitleScale), 8);
        y += rowH;

        yOffsetField = addField(leftX, y + 9, colW, String.format(java.util.Locale.US, "%.1f", cfg.yPercent * 100.0f), 8);
        stayMsField = addField(rightX, y + 9, colW, String.valueOf(cfg.stayMs), 8);
        y += rowH;

        addRenderableWidget(Button.builder(toggleText("killstreak.sound_enabled", cfg.soundEnabled), btn -> {
            cfg.soundEnabled = !cfg.soundEnabled;
            btn.setMessage(toggleText("killstreak.sound_enabled", cfg.soundEnabled));
        }).bounds(leftX, y + 9, colW, 18).build());
        soundVolumeField = addField(rightX, y + 9, colW, String.valueOf((int) (cfg.soundVolume * 100)), 6);
        y += rowH;

        soundSourceField = addField(leftX, y + 9, colW * 2 + gap, cfg.soundSource, 256);
        y += rowH;

        timeoutField = addField(leftX, y + 9, colW, String.valueOf(cfg.resetTimeoutSeconds), 6);
        addRenderableWidget(Button.builder(Component.translatable("killstreak.open_sounds"), btn -> {
            Path soundsDir = KillstreakConfig.getSoundsDir();
            try {
                String os = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT);
                if (os.contains("win")) {
                    new ProcessBuilder("explorer.exe", soundsDir.toAbsolutePath().toString()).start();
                } else if (os.contains("mac")) {
                    new ProcessBuilder("open", soundsDir.toAbsolutePath().toString()).start();
                } else {
                    new ProcessBuilder("xdg-open", soundsDir.toAbsolutePath().toString()).start();
                }
            } catch (Exception ignored) {
            }
        }).bounds(rightX, y + 9, colW, 18).build());

        int bottomY = this.height - 26;
        int btnW = 100;
        addRenderableWidget(Button.builder(Component.translatable("killstreak.preview"), btn -> {
            applyFieldsToConfig();
            previewStartMs = System.currentTimeMillis();
            KillstreakSound.playConfiguredSound();
        }).bounds(this.width / 2 - btnW - 56, bottomY, btnW, 20).build());

        addRenderableWidget(Button.builder(Component.translatable("killstreak.reset"), btn -> {
            KillstreakConfig.resetDefaults();
            this.rebuildWidgets();
        }).bounds(this.width / 2 - 50, bottomY, btnW, 20).build());

        addRenderableWidget(Button.builder(Component.translatable("killstreak.save"), btn -> {
            applyFieldsToConfig();
            KillstreakConfig.save();
            onClose();
        }).bounds(this.width / 2 + 56, bottomY, btnW, 20).build());
    }

    private EditBox addField(int x, int y, int width, String initial, int maxLength) {
        EditBox field = new EditBox(this.font, x, y, width, 16, Component.empty());
        field.setMaxLength(maxLength);
        field.setValue(initial == null ? "" : initial);
        addRenderableWidget(field);
        return field;
    }

    private Component toggleText(String key, boolean value) {
        return Component.translatable(key).append(": ").append(Component.translatable(value ? "killstreak.on" : "killstreak.off"));
    }

    private void applyFieldsToConfig() {
        cfg.titleFormat = titleFormatField.getValue();
        cfg.subtitleFormat = subtitleFormatField.getValue();
        cfg.streakFormat = streakFormatField.getValue();
        cfg.titleColor = titleColorField.getValue().trim();
        cfg.subtitleColor = subtitleColorField.getValue().trim();
        cfg.streakColor = streakColorField.getValue().trim();
        cfg.titleScale = parseFloat(titleScaleField.getValue(), cfg.titleScale);
        cfg.subtitleScale = parseFloat(subtitleScaleField.getValue(), cfg.subtitleScale);
        cfg.yPercent = parseFloat(yOffsetField.getValue(), cfg.yPercent * 100.0f) / 100.0f;
        cfg.stayMs = parseInt(stayMsField.getValue(), cfg.stayMs);
        cfg.soundSource = soundSourceField.getValue().trim();
        cfg.soundVolume = parseFloat(soundVolumeField.getValue(), cfg.soundVolume * 100f) / 100f;
        cfg.resetTimeoutSeconds = parseInt(timeoutField.getValue(), cfg.resetTimeoutSeconds);
        cfg.sanitize();
    }

    private static float parseFloat(String s, float fallback) {
        try {
            return Float.parseFloat(s.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static int parseInt(String s, int fallback) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);

        int colW = 150;
        int gap = 12;
        int leftX = this.width / 2 - colW - gap / 2;
        int rightX = this.width / 2 + gap / 2;

        graphics.centeredText(this.font, this.title, this.width / 2, 10, 0xFFFFFFFF);

        int y = 50;
        graphics.text(this.font, Component.translatable("killstreak.title_format"), leftX, y, 0xFFCCCCCC);
        graphics.text(this.font, Component.translatable("killstreak.subtitle_format"), rightX, y, 0xFFCCCCCC);
        y += 30;
        graphics.text(this.font, Component.translatable("killstreak.streak_format"), rightX, y, 0xFFCCCCCC);
        y += 30;
        graphics.text(this.font, Component.translatable("killstreak.title_color"), leftX, y, 0xFFCCCCCC);
        graphics.text(this.font, Component.translatable("killstreak.subtitle_color"), rightX, y, 0xFFCCCCCC);
        int titleRgb = KillstreakConfig.parseHexColor(titleColorField.getValue(), 0xFF3333);
        int subRgb = KillstreakConfig.parseHexColor(subtitleColorField.getValue(), 0xFFFFFF);
        graphics.fill(leftX + colW - 18, y + 9, leftX + colW, y + 25, 0xFF000000 | titleRgb);
        graphics.fill(rightX + colW - 18, y + 9, rightX + colW, y + 25, 0xFF000000 | subRgb);
        y += 30;
        graphics.text(this.font, Component.translatable("killstreak.streak_color"), leftX, y, 0xFFCCCCCC);
        int streakRgb = KillstreakConfig.parseHexColor(streakColorField.getValue(), 0xD0D0D0);
        graphics.fill(leftX + colW - 18, y + 9, leftX + colW, y + 25, 0xFF000000 | streakRgb);
        y += 30;
        graphics.text(this.font, Component.translatable("killstreak.title_scale"), leftX, y, 0xFFCCCCCC);
        graphics.text(this.font, Component.translatable("killstreak.subtitle_scale"), rightX, y, 0xFFCCCCCC);
        y += 30;
        graphics.text(this.font, Component.translatable("killstreak.y_offset"), leftX, y, 0xFFCCCCCC);
        graphics.text(this.font, Component.translatable("killstreak.duration"), rightX, y, 0xFFCCCCCC);
        y += 30;
        graphics.text(this.font, Component.translatable("killstreak.sound_volume"), rightX, y, 0xFFCCCCCC);
        y += 30;
        graphics.text(this.font, Component.translatable("killstreak.sound_source"), leftX, y, 0xFFCCCCCC);
        y += 30;
        graphics.text(this.font, Component.translatable("killstreak.reset_timeout"), leftX, y, 0xFFCCCCCC);

        if (previewStartMs > 0L) {
            long elapsed = System.currentTimeMillis() - previewStartMs;
            String titlePreview = cfg.titleFormat.replace("{streak}", "3").replace("{kills}", "3").replace("{name}", "FranCeskoKits");
            String subPreview = cfg.subtitleFormat.replace("{streak}", "3").replace("{kills}", "3").replace("{name}", "FranCeskoKits");
            String streakPreview = cfg.showStreakLine
                    ? cfg.streakFormat.replace("{streak}", "3").replace("{kills}", "3").replace("{name}", "FranCeskoKits")
                    : "";
            KillstreakHud.renderOverlay(graphics, cfg, elapsed, titlePreview, subPreview, streakPreview);
            if (elapsed > (long) cfg.fadeInMs + cfg.stayMs + cfg.fadeOutMs) {
                previewStartMs = 0L;
            }
        }
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this.parent);
        }
    }
}
