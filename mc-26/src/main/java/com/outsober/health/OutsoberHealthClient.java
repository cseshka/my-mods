package com.outsober.health;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Field;
import java.util.Locale;

public class OutsoberHealthClient implements ClientModInitializer {
    private static final String[] MODE_NAMES = {"Вы + противник", "Только вы", "Только противник"};
    /** Сколько тиков показывать последнюю цель после того, как прицел с неё ушёл. */
    private static final int TARGET_MEMORY_TICKS = 60;

    private static KeyMapping toggleKey, modeKey, settingsKey;
    private static LivingEntity lastTarget;
    private static long lastSeen;

    // Поля игры читаем через рефлексию: в 26.x они уже с "настоящими" именами,
    // но если Mojang их переименует, мод не упадёт, а просто не покажет HP противника.
    private static Field crosshairField, hitResultField;
    private static boolean crosshairMissing, hitResultMissing;

    @Override
    public void onInitializeClient() {
        Config.load();
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("outsober_health", "main"));

        toggleKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.outsober_health.toggle", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, category));
        modeKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.outsober_health.mode", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, category));
        settingsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.outsober_health.settings", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_GRAVE_ACCENT, category));

        ClientTickEvents.END_CLIENT_TICK.register(OutsoberHealthClient::tick);
        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("outsober_health", "health"),
                OutsoberHealthClient::renderHud);
    }

    private static void tick(Minecraft mc) {
        Config c = Config.get();
        while (toggleKey.consumeClick()) {
            c.enabled = !c.enabled;
            Config.save();
            notify(mc, "True Health: " + (c.enabled ? "включён" : "выключен"));
        }
        while (modeKey.consumeClick()) {
            c.mode = (c.mode + 1) % MODE_NAMES.length;
            Config.save();
            notify(mc, "True Health: " + MODE_NAMES[c.mode]);
        }
        while (settingsKey.consumeClick()) {
            if (!SettingsScreen.open) mc.gui.setScreen(new SettingsScreen());
        }

        if (mc.player != null && mc.level != null) {
            Entity picked = pickedEntity(mc);
            if (picked instanceof LivingEntity le && le != mc.player && le.isAlive()) {
                lastTarget = le;
                lastSeen = mc.level.getGameTime();
            }
        } else {
            lastTarget = null;
        }
    }

    private static Entity pickedEntity(Minecraft mc) {
        if (!crosshairMissing) {
            try {
                if (crosshairField == null) crosshairField = Minecraft.class.getField("crosshairPickEntity");
                if (crosshairField.get(mc) instanceof Entity e) return e;
            } catch (Throwable t) {
                crosshairMissing = true;
            }
        }
        if (!hitResultMissing) {
            try {
                if (hitResultField == null) hitResultField = Minecraft.class.getField("hitResult");
                if (hitResultField.get(mc) instanceof EntityHitResult r) return r.getEntity();
            } catch (Throwable t) {
                hitResultMissing = true;
            }
        }
        return null;
    }

    private static void notify(Minecraft mc, String msg) {
        if (mc.player != null) mc.player.sendSystemMessage(Component.literal(msg));
    }

    private static void renderHud(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Config c = Config.get();
        if (!c.enabled || mc.player == null || mc.level == null) return;
        if (mc.options.hideGui || SettingsScreen.open) return;

        String self = fmt(mc.player.getHealth());
        String enemy = null;
        if (lastTarget != null && lastTarget.isAlive()
                && mc.level.getGameTime() - lastSeen <= TARGET_MEMORY_TICKS) {
            enemy = fmt(lastTarget.getHealth());
        }
        drawLine(g, mc.font, self, enemy);
    }

    /** Позиция считается от низа/центра экрана, поэтому не зависит от разрешения и GUI scale. */
    static void drawLine(GuiGraphicsExtractor g, Font font, String self, String enemy) {
        Config c = Config.get();
        int x = g.guiWidth() / 2 + 10 + c.offsetX;   // левый край шкалы сытости
        int y = g.guiHeight() - 59 + c.offsetY;      // над шкалой сытости и пузырями воздуха
        if (c.mode != 2) {
            g.text(font, self, x, y, 0xFF000000 | c.selfColor, true);
            x += font.width(self) + 8;
        }
        if (c.mode != 1 && enemy != null) {
            g.text(font, enemy, x, y, 0xFF000000 | c.enemyColor, true);
        }
    }

    static String fmt(float hp) {
        return String.format(Locale.ROOT, "%.2f", hp);
    }
}
