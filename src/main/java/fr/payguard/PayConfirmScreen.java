package fr.payguard;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class PayConfirmScreen extends Screen {

    private static final int PANEL_W = 280;
    private static final int PANEL_H = 172;

    private static final int GOLD = 0xFFFFD700;
    private static final int GRAY = 0xFFAAAAAA;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int RED = 0xFFFF5555;
    private static final int ORANGE = 0xFFFFAA00;
    private static final int GREEN = 0xFF55FF55;

    private final String target;
    private final String amountRaw;
    private final Double amountValue;
    private final boolean targetOnline;
    private final Runnable onConfirm;
    private final long openedAt = System.currentTimeMillis();

    private ButtonWidget yesButton;

    public PayConfirmScreen(String target, String amountRaw, Runnable onConfirm) {
        super(Text.literal("Confirmer le paiement"));
        this.target = target;
        this.amountRaw = amountRaw;
        this.amountValue = parseAmount(amountRaw);
        this.onConfirm = onConfirm;

        MinecraftClient mc = MinecraftClient.getInstance();
        this.targetOnline = mc.getNetworkHandler() != null
                && mc.getNetworkHandler().getPlayerListEntry(target) != null;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int py = (this.height - PANEL_H) / 2;
        int by = py + PANEL_H - 30;

        yesButton = this.addDrawableChild(ButtonWidget.builder(Text.literal("Oui, payer"), b -> {
            this.client.setScreen(null);
            onConfirm.run();
        }).dimensions(cx - 125, by, 120, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Annuler"), b -> {
            this.client.setScreen(null);
        }).dimensions(cx + 5, by, 120, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        long left = 1000 - (System.currentTimeMillis() - openedAt);
        boolean ready = left <= 0;
        yesButton.active = ready;
        yesButton.setMessage(Text.literal(ready ? "Oui, payer" : "Oui, payer (" + (left / 1000 + 1) + ")"));
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);

        int cx = this.width / 2;
        int px = (this.width - PANEL_W) / 2;
        int py = (this.height - PANEL_H) / 2;

        // Cadre doré + fond
        ctx.fill(px - 2, py - 2, px + PANEL_W + 2, py + PANEL_H + 2, 0xFFFFC828);
        ctx.fill(px, py, px + PANEL_W, py + PANEL_H, 0xF0121218);

        // En-tête
        ctx.fill(px, py, px + PANEL_W, py + 24, 0xFF3A2E0A);
        ctx.fill(px, py + 24, px + PANEL_W, py + 25, 0xFFFFC828);

        // Icône pièce
        ctx.fill(px + 10, py + 6, px + 24, py + 20, GOLD);
        ctx.fill(px + 12, py + 8, px + 22, py + 18, 0xFFFFE680);
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("$"), px + 17, py + 9, 0xFF5A4300);

        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Confirmer le paiement"),
                cx + 8, py + 8, GOLD);

        // Destinataire
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Destinataire"), cx, py + 33, GRAY);
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal(target), cx, py + 45, WHITE);

        // Montant en gros
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(cx, py + 62f);
        ctx.getMatrices().scale(2f, 2f);
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("$" + amountRaw), 0, 0, GOLD);
        ctx.getMatrices().popMatrix();

        // Montant développé
        if (amountValue != null) {
            String full = spaced(Math.round(amountValue)) + " $";
            ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("= " + full), cx, py + 84, GRAY);
        } else {
            ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Montant non reconnu, vérifie bien !"),
                    cx, py + 84, ORANGE);
        }

        // Statut du joueur
        if (targetOnline) {
            ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Joueur trouvé en ligne"),
                    cx, py + 98, GREEN);
        } else {
            ctx.drawCenteredTextWithShadow(this.textRenderer,
                    Text.literal("Joueur introuvable dans la liste : vérifie le pseudo"), cx, py + 98, ORANGE);
        }

        // Alerte gros montant
        if (amountValue != null && amountValue >= 1_000_000) {
            ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Montant élevé !"),
                    cx, py + 112, RED);
        }

        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Cette action est irréversible."),
                cx, py + 126, 0xFF777777);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private static Double parseAmount(String raw) {
        String s = raw.trim().toLowerCase().replace(",", "").replace("$", "");
        double mult = 1;
        if (s.endsWith("k")) { mult = 1e3; s = s.substring(0, s.length() - 1); }
        else if (s.endsWith("m")) { mult = 1e6; s = s.substring(0, s.length() - 1); }
        else if (s.endsWith("b")) { mult = 1e9; s = s.substring(0, s.length() - 1); }
        else if (s.endsWith("t")) { mult = 1e12; s = s.substring(0, s.length() - 1); }
        try {
            return Double.parseDouble(s) * mult;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String spaced(long n) {
        return String.valueOf(n).replaceAll("\\B(?=(\\d{3})+(?!\\d))", " ");
    }
}
