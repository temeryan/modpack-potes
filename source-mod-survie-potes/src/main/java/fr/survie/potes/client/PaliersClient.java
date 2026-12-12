package fr.survie.potes.client;

import java.util.Set;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * CLIENT SEULEMENT (Apotheosis installé) : le palier du monde est imposé par le serveur selon la dimension,
 * donc l'écran « choix du palier du monde » d'Apotheosis (Ctrl+T) et son tutoriel ne s'ouvrent plus : la touche ne fait rien.
 * 1.7.2 : on ne touche PLUS aux touches du clavier ni à options.txt (avant : la touche était détachée toutes les 100 ticks, et
 * l'enregistrement des options pendant le chargement du jeu remettait à zéro les touches personnalisées des joueurs).
 * Reconnaissance par NOM de classe : aucune classe d'Apotheosis chargée ici.
 */
public final class PaliersClient {
    private PaliersClient() {}

    private static final Set<String> ECRANS = Set.of(
            "dev.shadowsoffire.apotheosis.client.WorldTierSelectScreen",
            "dev.shadowsoffire.apotheosis.client.WorldTierTutorialScreen",
            "dev.shadowsoffire.apotheosis.client.WorldTierDetailScreen");

    public static void ouverture(ScreenEvent.Opening e) {
        if (e.getNewScreen() != null && ECRANS.contains(e.getNewScreen().getClass().getName())) e.setCanceled(true);
    }
}
