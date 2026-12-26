package com.killstreak.hud;

import com.killstreak.config.KillstreakConfig;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3x2fStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class KillstreakHud {
    private static final Identifier HUD_ID = Identifier.fromNamespaceAndPath("killstreak", "overlay");
    private static final List<KillPopup> POPUPS = new ArrayList<>();

    private record KillPopup(String title, String subtitle, String streakLine,
                             Vec3 worldPos, long createdMs) {
    }

    public static void register() {
        HudElementRegistry.addLast(HUD_ID, KillstreakHud::render);
    }

    public static void showAt(String title, String subtitle, String streakLine, Vec3 worldPos) {
        POPUPS.add(new KillPopup(
                title == null ? "" : title,
                subtitle == null ? "" : subtitle,
                streakLine == null ? "" : streakLine,
                worldPos,
                System.currentTimeMillis()
        ));
        while (POPUPS.size() > 8) {
            POPUPS.remove(0);
        }
    }

    public static void clear() {
        POPUPS.clear();
    }

    public static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        KillstreakConfig cfg = KillstreakConfig.get();
        if (!cfg.enabled || POPUPS.isEmpty()) {
            return;
        }

        Minecraft client = Minecraft.getInstance();
        if (client == null || client.font == null) {
            return;
        }

        int screenW = graphics.guiWidth();
        int screenH = graphics.guiHeight();
        long now = System.currentTimeMillis();
        long totalDuration = (long) cfg.fadeInMs + cfg.stayMs + cfg.fadeOutMs;

        Iterator<KillPopup> it = POPUPS.iterator();
        while (it.hasNext()) {
            KillPopup popup = it.next();
            long elapsed = now - popup.createdMs();
            if (totalDuration <= 0 || elapsed >= totalDuration) {
                it.remove();
                continue;
            }

            float progress = Math.max(0.0f, Math.min(1.0f, elapsed / (float) totalDuration));

            if (popup.worldPos() != null && client.level != null && client.gameRenderer != null) {
                Vec3 anchor = popup.worldPos().add(0.0, progress * 0.45, 0.0);
                Projected projected = projectToScreen(client, anchor, screenW, screenH);
                if (projected == null) {
                    continue;
                }
                float distScale = (float) Math.max(0.55, Math.min(1.25, 7.5 / Math.max(2.5, projected.distance)));
                renderOverlayAt(graphics, cfg, elapsed, popup.title(), popup.subtitle(), popup.streakLine(),
                        projected.screenX, projected.screenY, distScale);
            } else {
                float x = screenW / 2.0f;
                float y = (screenH * cfg.yPercent) + cfg.yOffset;
                renderOverlayAt(graphics, cfg, elapsed, popup.title(), popup.subtitle(), popup.streakLine(),
                        x, y, 1.0f);
            }
        }
    }

    private record Projected(float screenX, float screenY, double distance) {
    }

    private static Projected projectToScreen(Minecraft client, Vec3 worldPos, int screenW, int screenH) {
        Camera camera = client.gameRenderer.getMainCamera();
        Vec3 camPos = camera.position();
        double dx = worldPos.x - camPos.x;
        double dy = worldPos.y - camPos.y;
        double dz = worldPos.z - camPos.z;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);

        Quaternionf invRot = new Quaternionf(camera.rotation()).conjugate();
        Vector3f view = new Vector3f((float) dx, (float) dy, (float) dz).rotate(invRot);

        if (view.z >= -0.05f) {
            return null;
        }

        double fovDeg = client.options.fov().get();
        double fovRad = Math.toRadians(fovDeg);
        double halfH = Math.tan(fovRad / 2.0);
        double aspect = (double) screenW / Math.max(1.0, (double) screenH);

        double ndcX = (view.x / (-view.z)) / (halfH * aspect);
        double ndcY = (view.y / (-view.z)) / halfH;

        float screenX = (float) ((ndcX + 1.0) * 0.5 * screenW);
        float screenY = (float) ((1.0 - ndcY) * 0.5 * screenH);

        return new Projected(screenX, screenY, distance);
    }

    public static void renderOverlay(GuiGraphicsExtractor graphics, KillstreakConfig cfg, long elapsed,
                                     String titleStr, String subtitleStr, String streakStr) {
        float x = graphics.guiWidth() / 2.0f;
        float y = (graphics.guiHeight() * cfg.yPercent) + cfg.yOffset;
        renderOverlayAt(graphics, cfg, elapsed, titleStr, subtitleStr, streakStr, x, y, 1.0f);
    }

    public static void renderOverlayAt(GuiGraphicsExtractor graphics, KillstreakConfig cfg, long elapsed,
                                       String titleStr, String subtitleStr, String streakStr,
                                       float centerX, float startY, float extraScale) {
        long totalDuration = (long) cfg.fadeInMs + cfg.stayMs + cfg.fadeOutMs;
        if (totalDuration <= 0 || elapsed < 0 || elapsed >= totalDuration) {
            return;
        }

        float alphaFloat;
        if (cfg.fadeInMs > 0 && elapsed < cfg.fadeInMs) {
            alphaFloat = elapsed / (float) cfg.fadeInMs;
        } else if (elapsed < cfg.fadeInMs + cfg.stayMs) {
            alphaFloat = 1.0f;
        } else if (cfg.fadeOutMs > 0) {
            long fadeElapsed = elapsed - cfg.fadeInMs - cfg.stayMs;
            alphaFloat = 1.0f - (fadeElapsed / (float) cfg.fadeOutMs);
        } else {
            alphaFloat = 0.0f;
        }

        int alpha = Math.max(0, Math.min(255, (int) (alphaFloat * 255.0f)));
        if (alpha < 5) {
            return;
        }

        Minecraft client = Minecraft.getInstance();
        if (client == null || client.font == null) {
            return;
        }
        Font font = client.font;

        int titleRgb = KillstreakConfig.parseHexColor(cfg.titleColor, 0xFF3333);
        int subtitleRgb = KillstreakConfig.parseHexColor(cfg.subtitleColor, 0xFFFFFF);
        int streakRgb = KillstreakConfig.parseHexColor(cfg.streakColor, 0xD0D0D0);

        int titleArgb = (alpha << 24) | titleRgb;
        int subtitleArgb = (alpha << 24) | subtitleRgb;
        int streakArgb = (alpha << 24) | streakRgb;

        Matrix3x2fStack matrices = graphics.pose();

        float popScale = 1.0f;
        if (cfg.fadeInMs > 0 && elapsed < cfg.fadeInMs) {
            float progress = elapsed / (float) cfg.fadeInMs;
            popScale = 1.18f - 0.18f * progress;
        }

        float tScale = cfg.titleScale * extraScale;
        float sScale = cfg.subtitleScale * extraScale;
        float stScale = cfg.streakScale * extraScale;
        float spacing = cfg.lineSpacing * extraScale;

        float totalH = 0.0f;
        if (!titleStr.isEmpty()) totalH += font.lineHeight * tScale;
        if (!subtitleStr.isEmpty()) totalH += spacing + font.lineHeight * sScale;
        if (cfg.showStreakLine && !streakStr.isEmpty()) totalH += Math.max(1.0f, spacing - 1.0f) + font.lineHeight * stScale;

        float cursorY = startY - totalH;

        if (!titleStr.isEmpty()) {
            MutableComponent titleText = Component.literal(titleStr).setStyle(Style.EMPTY.withBold(cfg.titleBold));
            int titleW = font.width(titleText);
            float scaledH = font.lineHeight * tScale;

            matrices.pushMatrix();
            matrices.translate(centerX, cursorY + scaledH / 2.0f);
            matrices.scale(tScale * popScale, tScale * popScale);
            graphics.text(font, titleText, -titleW / 2, -font.lineHeight / 2, titleArgb, cfg.shadow);
            matrices.popMatrix();

            cursorY += scaledH + spacing;
        }

        if (!subtitleStr.isEmpty()) {
            Component subText = Component.literal(subtitleStr);
            int subW = font.width(subText);
            float scaledH = font.lineHeight * sScale;

            matrices.pushMatrix();
            matrices.translate(centerX, cursorY);
            matrices.scale(sScale, sScale);
            graphics.text(font, subText, -subW / 2, 0, subtitleArgb, cfg.shadow);
            matrices.popMatrix();

            cursorY += scaledH + Math.max(1.0f, spacing - 1.0f);
        }

        if (cfg.showStreakLine && !streakStr.isEmpty()) {
            Component streakText = Component.literal(streakStr);
            int streakW = font.width(streakText);

            matrices.pushMatrix();
            matrices.translate(centerX, cursorY);
            matrices.scale(stScale, stScale);
            graphics.text(font, streakText, -streakW / 2, 0, streakArgb, cfg.shadow);
            matrices.popMatrix();
        }
    }
}
