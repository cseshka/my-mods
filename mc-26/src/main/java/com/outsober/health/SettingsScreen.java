package com.outsober.health;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class SettingsScreen extends Screen {
    static boolean open = false;

    private static final int[] PRESETS = {0x55FF55, 0xFF5555, 0xFFFF55, 0x5555FF, 0xFFFFFF, 0xFFAA00};
    private int selfPreset = 0, enemyPreset = 1;

    public SettingsScreen() {
        super(Component.literal("healthindecator-bycseshka"));
    }

    @Override
    protected void init() {
        open = true;
        Config c = Config.get();
        int cx = width / 2;
        int y = height / 2 - 95;
        column(cx - 155, y, true);
        column(cx + 5, y, false);

        int y2 = y + 4 * 24 + 8;
        addRenderableWidget(new IntSlider(cx - 155, y2, 150, "Смещение X", -150, 150, c.offsetX, v -> c.offsetX = v));
        addRenderableWidget(new IntSlider(cx + 5, y2, 150, "Смещение Y", -60, 60, c.offsetY, v -> c.offsetY = v));

        addRenderableWidget(Button.builder(Component.literal("Сбросить настройки"), b -> {
            Config.reset();
            rebuildWidgets();
        }).bounds(cx - 155, y2 + 26, 150, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Готово"), b -> onClose())
                .bounds(cx + 5, y2 + 26, 150, 20).build());
    }

    private void column(int x, int y, boolean self) {
        Config c = Config.get();
        addRenderableWidget(Button.builder(Component.literal("Пресет: цвет"), b -> {
            if (self) { selfPreset = (selfPreset + 1) % PRESETS.length; c.selfColor = PRESETS[selfPreset]; }
            else { enemyPreset = (enemyPreset + 1) % PRESETS.length; c.enemyColor = PRESETS[enemyPreset]; }
            rebuildWidgets();
        }).bounds(x, y + 12, 150, 20).build());

        int color = self ? c.selfColor : c.enemyColor;
        String[] names = {"R", "G", "B"};
        int[] shifts = {16, 8, 0};
        for (int i = 0; i < 3; i++) {
            final int shift = shifts[i];
            addRenderableWidget(new IntSlider(x, y + 12 + 24 * (i + 1), 150, names[i], 0, 255,
                    (color >> shift) & 255, v -> {
                if (self) c.selfColor = withChannel(c.selfColor, shift, v);
                else c.enemyColor = withChannel(c.enemyColor, shift, v);
            }));
        }
    }

    private static int withChannel(int color, int shift, int v) {
        return (color & ~(0xFF << shift)) | (v << shift);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        int cx = width / 2;
        int y = height / 2 - 95;
        String title = "healthindecator-bycseshka — настройки HUD";
        g.text(font, title, cx - font.width(title) / 2, y - 12, 0xFFFFFFFF, true);
        g.text(font, "Вы", cx - 155, y + 2, 0xFF000000 | Config.get().selfColor, true);
        g.text(font, "Противник", cx + 5, y + 2, 0xFF000000 | Config.get().enemyColor, true);
        // предпросмотр на реальной позиции HUD
        OutsoberHealthClient.drawLine(g, font, "20.00", "14.50");
    }

    @Override
    public void removed() {
        open = false;
        Config.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static class IntSlider extends AbstractSliderButton {
        interface Setter { void set(int v); }
        private final String label;
        private final int min, max;
        private final Setter setter;

        IntSlider(int x, int y, int w, String label, int min, int max, int val, Setter setter) {
            super(x, y, w, 20, Component.empty(), (val - min) / (double) (max - min));
            this.label = label; this.min = min; this.max = max; this.setter = setter;
            updateMessage();
        }

        private int intValue() { return min + (int) Math.round(value * (max - min)); }

        @Override
        protected void updateMessage() {
            if (label != null) setMessage(Component.literal(label + ": " + intValue()));
        }

        @Override
        protected void applyValue() {
            setter.set(intValue());
        }
    }
}
