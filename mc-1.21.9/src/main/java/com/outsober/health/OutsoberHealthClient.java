package com.outsober.health;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

public class OutsoberHealthClient implements ClientModInitializer {
    private static final KeyBinding.Category CATEGORY =
            KeyBinding.Category.create(Identifier.of("outsober_health", "main"));
    private static final String[] MODE_NAMES = {"Вы + противник", "Только вы", "Только противник"};
    /** Сколько тиков показывать последнюю цель после того, как прицел с неё ушёл. */
    private static final int TARGET_MEMORY_TICKS = 60;

    private static KeyBinding toggleKey, modeKey, settingsKey;
    private static LivingEntity lastTarget;
    private static long lastSeen;

    @Override
    public void onInitializeClient() {
        Config.load();
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.outsober_health.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, CATEGORY));
        modeKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.outsober_health.mode", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, CATEGORY));
        settingsKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.outsober_health.settings", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_GRAVE_ACCENT, CATEGORY));

        ClientTickEvents.END_CLIENT_TICK.register(OutsoberHealthClient::tick);
        HudRenderCallback.EVENT.register(OutsoberHealthClient::renderHud);
    }

    private static void tick(MinecraftClient mc) {
        Config c = Config.get();
        while (toggleKey.wasPressed()) {
            c.enabled = !c.enabled;
            Config.save();
            notify(mc, "True Health: " + (c.enabled ? "включён" : "выключен"));
        }
        while (modeKey.wasPressed()) {
            c.mode = (c.mode + 1) % MODE_NAMES.length;
            Config.save();
            notify(mc, "True Health: " + MODE_NAMES[c.mode]);
        }
        while (settingsKey.wasPressed()) {
            if (mc.currentScreen == null) mc.setScreen(new SettingsScreen());
        }

        if (mc.player != null && mc.world != null) {
            if (mc.targetedEntity instanceof LivingEntity le && le != mc.player && le.isAlive()) {
                lastTarget = le;
                lastSeen = mc.world.getTime();
            }
        } else {
            lastTarget = null;
        }
    }

    private static void notify(MinecraftClient mc, String msg) {
        if (mc.player != null) mc.player.sendMessage(Text.literal(msg), true);
    }

    private static void renderHud(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Config c = Config.get();
        if (!c.enabled || mc.player == null || mc.world == null) return;
        if (mc.options.hudHidden || mc.currentScreen instanceof SettingsScreen) return;

        String self = fmt(mc.player.getHealth());
        String enemy = null;
        if (lastTarget != null && lastTarget.isAlive()
                && mc.world.getTime() - lastSeen <= TARGET_MEMORY_TICKS) {
            enemy = fmt(lastTarget.getHealth());
        }
        drawLine(ctx, mc.textRenderer, ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight(), self, enemy);
    }

    /** Рисует строку над шкалой сытости. Позиция считается от низа/центра экрана, поэтому не зависит от разрешения и GUI scale. */
    static void drawLine(DrawContext ctx, TextRenderer tr, int w, int h, String self, String enemy) {
        Config c = Config.get();
        int x = w / 2 + 10 + c.offsetX;      // левый край шкалы сытости
        int y = h - 59 + c.offsetY;          // над шкалой сытости и пузырями воздуха
        if (c.mode != 2) {
            ctx.drawTextWithShadow(tr, self, x, y, 0xFF000000 | c.selfColor);
            x += tr.getWidth(self) + 8;
        }
        if (c.mode != 1 && enemy != null) {
            ctx.drawTextWithShadow(tr, enemy, x, y, 0xFF000000 | c.enemyColor);
        }
    }

    static String fmt(float hp) {
        return String.format(Locale.ROOT, "%.2f", hp);
    }
}
