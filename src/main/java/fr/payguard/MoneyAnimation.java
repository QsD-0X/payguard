package fr.payguard;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.sound.SoundEvents;

import java.util.ArrayList;
import java.util.List;

public class MoneyAnimation {

    private record Entry(String from, String amount, long start) {}
    private record Center(String from, String amount, double value, long start) {}

    private static final List<Entry> ENTRIES = new ArrayList<>();
    private static Center center = null;

    private static final long DURATION = 4500;
    private static final long SLIDE = 350;
    private static final long CENTER_DURATION = 5500;
    private static final int MAX_VISIBLE = 6;
    private static final int GREEN = 0x55FF55;

    // Fusée en pixel art (11 colonnes). R=rouge W=blanc B=hublot Y/O=flamme
    private static final String[] ROCKET = {
            ".....R.....",
            "....RRR....",
            "...RRRRR...",
            "...WWWWW...",
            "...WBBBW...",
            "...WBBBW...",
            "...WBBBW...",
            "...WWWWW...",
            "..RWWWWWR..",
            ".RRWWWWWRR.",
            "RR..WWW..RR",
            "R...YYY...R",
            "....YYY....",
            ".....O....."
    };

    public static void trigger(String from, String rawAmount) {
        String amount = rawAmount.replaceAll("[.,]+$", "").trim();
        long now = System.currentTimeMillis();

        ENTRIES.add(new Entry(from, amount, now));
        while (ENTRIES.size() > MAX_VISIBLE) ENTRIES.remove(0);

        double value = parseAmount(amount);
        if (value >= 1_000_000) {
            center = new Center(from, amount, value, now);
        }

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            mc.player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);
            if (value >= 1_000_000_000) {
                mc.player.playSound(SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH, 1.0f, 1.0f);
                mc.player.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
            } else if (value >= 100_000_000) {
                mc.player.playSound(SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, 1.0f, 1.0f);
            } else if (value >= 1_000_000) {
                mc.player.playSound(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.0f, 1.2f);
            } else {
                mc.player.playSound(SoundEvents.ENTITY_PLAYER_LEVELUP, 0.8f, 1.5f);
            }
        }
    }

    // ---------- Utilitaires ----------

    private static int col(float alpha, int rgb) {
        int a = Math.max(8, Math.min(255, (int) (alpha * 255)));
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    private static double parseAmount(String raw) {
        String s = raw.trim().toLowerCase().replace(",", "").replace("$", "").replace(" ", "");
        double mult = 1;
        if (s.endsWith("k")) { mult = 1e3; s = s.substring(0, s.length() - 1); }
        else if (s.endsWith("m")) { mult = 1e6; s = s.substring(0, s.length() - 1); }
        else if (s.endsWith("b")) { mult = 1e9; s = s.substring(0, s.length() - 1); }
        else if (s.endsWith("t")) { mult = 1e12; s = s.substring(0, s.length() - 1); }
        try {
            return Double.parseDouble(s) * mult;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String tierTitle(double v) {
        if (v >= 1_000_000_000) return "\u2605 TO THE MOON \u2605";
        if (v >= 100_000_000) return "\u2605 WHALE \u2605";
        return "\u2605 BIG MONEY \u2605";
    }

    private static int tierColor(double v) {
        if (v >= 1_000_000_000) return 0xAA55FF;
        if (v >= 100_000_000) return 0x55FFFF;
        return 0xFFD700;
    }

    private static void drawHead(DrawContext ctx, MinecraftClient mc, String name,
                                 int x, int y, int size, float fade) {
        ClientPlayNetworkHandler handler = mc.getNetworkHandler();
        PlayerListEntry pe = handler != null ? handler.getPlayerListEntry(name) : null;
        if (pe != null) {
            PlayerSkinDrawer.draw(ctx, pe.getSkinTextures(), x, y, size, col(fade, 0xFFFFFF));
        } else {
            ctx.fill(x, y, x + size, y + size, col(fade, 0x555555));
            String initial = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
            ctx.drawTextWithShadow(mc.textRenderer, initial, x + size / 2 - 3, y + size / 2 - 4,
                    col(fade, 0xFFFFFF));
        }
    }

    // ---------- Rendu ----------

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        long now = System.currentTimeMillis();
        renderCenter(ctx, mc, now);
        renderToasts(ctx, mc, now);
    }

    private static void renderCenter(DrawContext ctx, MinecraftClient mc, long now) {
        if (center == null) return;
        long t = now - center.start();
        if (t > CENTER_DURATION) { center = null; return; }

        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();
        int cx = sw / 2;

        float fadeIn = Math.min(1f, t / 300f);
        float fadeOut = t > CENTER_DURATION - 600 ? (CENTER_DURATION - t) / 600f : 1f;
        float fade = Math.max(0f, Math.min(fadeIn, fadeOut));

        double v = center.value();
        int color = tierColor(v);
        boolean rocket = v >= 1_000_000_000;

        int top = (int) (sh * 0.12);
        int s = 4;
        int iconH = rocket ? ROCKET.length * s : 24;

        // Etincelles
        int n = v >= 1_000_000_000 ? 40 : (v >= 100_000_000 ? 28 : 16);
        for (int k = 0; k < n; k++) {
            float px = cx + (float) (Math.sin(k * 12.9898) * 120);
            float py = top + 120 - ((t * 0.05f + k * 23) % 130);
            float tw = 0.5f + 0.5f * (float) Math.sin(t / 120.0 + k);
            int rgb = (k % 2 == 0) ? color : 0xFFD700;
            ctx.fill((int) px, (int) py, (int) px + 2, (int) py + 2, col(fade * tw, rgb));
        }

        if (rocket) {
            float rise = t < 700 ? 1f - (float) Math.pow(1f - t / 700f, 3) : 1f;
            float leave = t > CENTER_DURATION - 600 ? (t - (CENTER_DURATION - 600)) / 600f : 0f;
            float bob = (float) Math.sin(t / 250.0) * 2f;
            int rx = cx - (11 * s) / 2;
            int ry = (int) (top + (1f - rise) * 90 + bob - leave * leave * 120);
            boolean flick = ((t / 90) % 2) == 0;

            for (int r = 0; r < ROCKET.length; r++) {
                for (int c = 0; c < 11; c++) {
                    char ch = ROCKET[r].charAt(c);
                    int rgb = switch (ch) {
                        case 'R' -> 0xE03030;
                        case 'W' -> 0xF2F2F2;
                        case 'B' -> 0x2A2A33;
                        case 'Y' -> flick ? 0xFFD030 : 0xFF9020;
                        case 'O' -> flick ? 0xFF8020 : 0xFF5010;
                        default -> -1;
                    };
                    if (rgb < 0) continue;
                    ctx.fill(rx + c * s, ry + r * s, rx + (c + 1) * s, ry + (r + 1) * s, col(fade, rgb));
                }
            }
            drawHead(ctx, mc, center.from(), rx + 4 * s, ry + 4 * s, 3 * s, fade);
        } else {
            ctx.fill(cx - 14, top - 2, cx + 14, top + 26, col(fade, color));
            ctx.fill(cx - 12, top, cx + 12, top + 24, col(fade, 0x101014));
            drawHead(ctx, mc, center.from(), cx - 10, top + 2, 20, fade);
        }

        int titleY = top + iconH + 8;
        ctx.drawCenteredTextWithShadow(mc.textRenderer, tierTitle(v), cx, titleY, col(fade, color));

        String amt = "$" + center.amount().toUpperCase().replace(" ", "");
        float pulse = 1f + 0.06f * (float) Math.sin(t / 180.0);
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(cx, titleY + 16f);
        ctx.getMatrices().scale(3f * pulse, 3f * pulse);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, amt, 0, 0, col(fade, 0xFFD700));
        ctx.getMatrices().popMatrix();

        ctx.drawCenteredTextWithShadow(mc.textRenderer, "from " + center.from(),
                cx, titleY + 50, col(fade, 0xFFFFFF));
    }

    private static void renderToasts(DrawContext ctx, MinecraftClient mc, long now) {
        if (ENTRIES.isEmpty()) return;
        int sw = ctx.getScaledWindowWidth();

        ENTRIES.removeIf(e -> now - e.start() > DURATION);

        int h = 24;
        int i = 0;
        for (Entry e : ENTRIES) {
            long t = now - e.start();

            String name = e.from();
            String amt = "+$" + e.amount().toUpperCase().replace(" ", "");

            int textW = Math.max(mc.textRenderer.getWidth(name), mc.textRenderer.getWidth(amt));
            int w = Math.max(110, 26 + textW + 10);

            float in = t < SLIDE ? 1f - (float) Math.pow(1f - t / (float) SLIDE, 3) : 1f;
            float out = t > DURATION - SLIDE ? (t - (DURATION - SLIDE)) / (float) SLIDE : 0f;
            float progress = in * (1f - out * out);
            float fade = 1f - out * 0.6f;

            int xTarget = sw - w - 4;
            int xOff = sw + 4;
            int x = (int) (xOff + (xTarget - xOff) * progress);
            int y = 36 + i * (h + 4);

            ctx.fill(x, y, x + w, y + h, col(fade * 0.9f, 0x0C1014));
            ctx.fill(x, y, x + 2, y + h, col(fade, GREEN));
            ctx.fill(x, y, x + w, y + 1, col(fade, GREEN));
            ctx.fill(x, y + h - 1, x + w, y + h, col(fade, GREEN));
            ctx.fill(x + w - 1, y, x + w, y + h, col(fade * 0.5f, GREEN));

            drawHead(ctx, mc, name, x + 6, y + 4, 16, fade);

            ctx.drawTextWithShadow(mc.textRenderer, name, x + 28, y + 4, col(fade, 0xFFFFFF));
            ctx.drawTextWithShadow(mc.textRenderer, amt, x + 28, y + 14, col(fade, GREEN));

            i++;
        }
    }
}
