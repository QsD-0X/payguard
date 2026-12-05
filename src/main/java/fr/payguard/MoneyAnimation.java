package fr.payguard;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public class MoneyAnimation {

    private record Entry(String from, String amount, long start) {}

    private static final List<Entry> ENTRIES = new ArrayList<>();
    private static final long DURATION = 4000;

    public static void trigger(String from, String amount) {
        ENTRIES.add(new Entry(from, amount, System.currentTimeMillis()));
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.4f));
        mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f));
    }

    private static int argb(float alpha, int r, int g, int b) {
        int a = Math.max(0, Math.min(255, (int) (alpha * 255)));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static void render(DrawContext ctx) {
        if (ENTRIES.isEmpty()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        long now = System.currentTimeMillis();
        int sw = ctx.getScaledWindowWidth();

        ENTRIES.removeIf(e -> now - e.start() > DURATION);

        int pw = 190, ph = 38;
        int i = 0;
        for (Entry e : ENTRIES) {
            long t = now - e.start();

            // Glissement depuis le haut (ease-out)
            float slide = t < 400 ? 1f - (float) Math.pow(1f - t / 400f, 3) : 1f;
            // Fondu de sortie
            float fade = t > DURATION - 600 ? (DURATION - t) / 600f : 1f;
            // Petit "pulse" au début
            float pulse = t < 600 ? 1f + 0.15f * (float) Math.sin(t / 600f * Math.PI) : 1f;

            int x = (sw - pw) / 2;
            int y = (int) (-ph + slide * (ph + 10)) + i * (ph + 6);

            // Cadre doré + fond
            ctx.fill(x - 1, y - 1, x + pw + 1, y + ph + 1, argb(fade, 255, 200, 40));
            ctx.fill(x, y, x + pw, y + ph, argb(fade * 0.85f, 20, 20, 20));

            // Texte
            ctx.drawCenteredTextWithShadow(mc.textRenderer, Text.literal("Argent reçu !"),
                    sw / 2, y + 5, argb(fade, 85, 255, 85));

            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate(sw / 2f, y + 18f);
            ctx.getMatrices().scale(pulse, pulse);
            ctx.drawCenteredTextWithShadow(mc.textRenderer, Text.literal("+ $" + e.amount()),
                    0, 0, argb(fade, 255, 215, 0));
            ctx.getMatrices().popMatrix();

            ctx.drawCenteredTextWithShadow(mc.textRenderer, Text.literal("de " + e.from()),
                    sw / 2, y + 28, argb(fade, 170, 170, 170));

            // Pièces qui tombent (première 1,6 s)
            if (t < 1600) {
                for (int k = 0; k < 14; k++) {
                    float seed = (k * 37 % 100) / 100f;
                    int cx = x + (int) (seed * pw);
                    float fall = (t / 1600f) * (50 + (k % 4) * 12);
                    int cy = y + ph - 4 + (int) fall;
                    float a = fade * (1f - t / 1600f);
                    ctx.fill(cx, cy, cx + 3, cy + 3, argb(a, 255, 215, 0));
                    ctx.fill(cx, cy, cx + 1, cy + 1, argb(a, 255, 255, 180));
                }
            }
            i++;
        }
    }
}
