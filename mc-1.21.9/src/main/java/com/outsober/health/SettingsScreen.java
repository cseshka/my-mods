package com.outsober.health;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

public class SettingsScreen extends Screen {
    private static final int[] PRESETS = {0x55FF55, 0xFF5555, 0xFFFF55, 0x5555FF, 0xFFFFFF, 0xFFAA00};
    private static final String[] PRESET_NAMES = {"Зелёный", "Красный", "Жёлтый", "Синий", "Белый", "Оранжевый"};
    private int selfPreset = 0, enemyPreset = 1;

    public SettingsScreen() {
        super(Text.literal("healthindecator-bycseshka"));
    }

    @Override
    protected void init() {
        Config c = Config.get();
        int cx = width / 2;
        int y = height / 2 - 95;
        column(cx - 155, y, true);
        column(cx + 5, y, false);

        int y2 = y + 4 * 24 + 8;
        addDrawableChild(new IntSlider(cx - 155, y2, 150, "Смещение X", -150, 150, c.offsetX, v -> c.offsetX = v));
        addDrawableChild(new IntSlider(cx + 5, y2, 150, "Смещение Y", -60, 60, c.offsetY, v -> c.offsetY = v));

        addDrawableChild(ButtonWidget.builder(Text.literal("Сбросить настройки"), b -> {
            Config.reset();
            clearAndInit();
        }).dimensions(cx - 155, y2 + 26, 150, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Готово"), b -> close())
                .dimensions(cx + 5, y2 + 26, 150, 20).build());
    }

    private void column(int x, int y, boolean self) {
        Config c = Config.get();
        addDrawableChild(ButtonWidget.builder(Text.literal("Пресет: цвет"), b -> {
            if (self) { selfPreset = (selfPreset + 1) % PRESETS.length; c.selfColor = PRESETS[selfPreset]; }
            else { enemyPreset = (enemyPreset + 1) % PRESETS.length; c.enemyColor = PRESETS[enemyPreset]; }
            clearAndInit();
        }).dimensions(x, y + 12, 150, 20).build());

        int color = self ? c.selfColor : c.enemyColor;
        String[] names = {"R", "G", "B"};
        int[] shifts = {16, 8, 0};
        for (int i = 0; i < 3; i++) {
            final int shift = shifts[i];
            addDrawableChild(new IntSlider(x, y + 12 + 24 * (i + 1), 150, names[i], 0, 255,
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
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        int cx = width / 2;
        int y = height / 2 - 95;
        ctx.drawCenteredTextWithShadow(textRenderer, "healthindecator-bycseshka — настройки HUD", cx, y - 12, 0xFFFFFF);
        ctx.drawTextWithShadow(textRenderer, "Вы", cx - 155, y + 2, 0xFF000000 | Config.get().selfColor);
        ctx.drawTextWithShadow(textRenderer, "Противник", cx + 5, y + 2, 0xFF000000 | Config.get().enemyColor);
        super.render(ctx, mouseX, mouseY, delta); // фон рисует сам Screen
        // предпросмотр на реальной позиции HUD
        OutsoberHealthClient.drawLine(ctx, textRenderer, width, height, "20.00", "14.50");
    }

    @Override
    public void removed() {
        Config.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private static class IntSlider extends SliderWidget {
        interface Setter { void set(int v); }
        private final String label;
        private final int min, max;
        private final Setter setter;

        IntSlider(int x, int y, int w, String label, int min, int max, int val, Setter setter) {
            super(x, y, w, 20, Text.empty(), (val - min) / (double) (max - min));
            this.label = label; this.min = min; this.max = max; this.setter = setter;
            updateMessage();
        }

        private int intValue() { return min + (int) Math.round(value * (max - min)); }

        @Override
        protected void updateMessage() {
            if (label != null) setMessage(Text.literal(label + ": " + intValue()));
        }

        @Override
        protected void applyValue() {
            setter.set(intValue());
        }
    }
}
