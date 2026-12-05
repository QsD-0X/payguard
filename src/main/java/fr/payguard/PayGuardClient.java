package fr.payguard;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.text.Text;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PayGuardClient implements ClientModInitializer {

    /**
     * Format du message reçu quand on te paye. A ADAPTER si DonutSMP change son message.
     * Groupe 1 = pseudo, groupe 2 = montant.
     */
    private static final Pattern RECEIVED = Pattern.compile(
            "(?i)(\\w{3,16}) (?:paid|sent|gave) you \\$?([\\d.,]+\\s?[kmbt]?)");

    private boolean bypass = false;
    private String pendingCommand = null;

    @Override
    public void onInitializeClient() {

        // 1) Argent reçu -> animation + son
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay) return;
            Matcher m = RECEIVED.matcher(message.getString());
            if (m.find()) {
                MoneyAnimation.trigger(m.group(1), m.group(2).trim());
            }
        });

        // 2) /pay -> on bloque et on demande confirmation
        ClientSendMessageEvents.ALLOW_COMMAND.register(command -> {
            if (bypass) return true;
            String[] p = command.trim().split("\\s+");
            if (p.length >= 3 && p[0].equalsIgnoreCase("pay")) {
                pendingCommand = command.trim();
                return false;
            }
            return true;
        });

        // Ouverture de l'écran au tick suivant (sinon le chat le referme)
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (pendingCommand != null && client.player != null) {
                String cmd = pendingCommand;
                pendingCommand = null;
                openConfirm(client, cmd);
            }
        });

        HudElementRegistry.attachElementAfter(VanillaHudElements.SUBTITLES,
                Identifier.of("payguard", "money_animation"),
                (ctx, tickCounter) -> MoneyAnimation.render(ctx));
    }

    private void openConfirm(MinecraftClient client, String cmd) {
        String[] p = cmd.split("\\s+");
        String target = p[1];
        String amount = p[2];

        client.setScreen(new ConfirmScreen(
                yes -> {
                    client.setScreen(null);
                    if (yes && client.player != null) {
                        bypass = true;
                        try {
                            client.player.networkHandler.sendChatCommand(cmd);
                        } finally {
                            bypass = false;
                        }
                    }
                },
                Text.literal("Confirmer le paiement"),
                Text.literal("Es-tu sûr de vouloir payer $" + amount + " à " + target + " ?"),
                Text.literal("Oui, payer"),
                Text.literal("Annuler")
        ));
    }
}
