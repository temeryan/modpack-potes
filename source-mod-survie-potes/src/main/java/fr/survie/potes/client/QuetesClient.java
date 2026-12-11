package fr.survie.potes.client;

import fr.survie.potes.quetes.QuiAValide;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

/** CLIENT SEULEMENT : en quittant un serveur, oublier sa table « qui a validé » (pas d'affichage périmé sur un autre serveur). */
public final class QuetesClient {
    private QuetesClient() {}

    public static void deconnexion(ClientPlayerNetworkEvent.LoggingOut e) { QuiAValide.oublier(); }
}
