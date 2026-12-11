package fr.survie.potes.client;

import com.mojang.blaze3d.platform.InputConstants;
import fr.survie.potes.SurviePotes;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.settings.KeyModifier;

/**
 * CLIENT SEULEMENT (Apotheosis installé) : le palier du monde est imposé par le serveur selon la dimension,
 * donc l'écran « choix du palier du monde » d'Apotheosis (Ctrl+T) et son tutoriel ne s'ouvrent plus,
 * et la touche est détachée (« non assignée » dans Contrôles) — si un joueur la réassigne, elle est re-détachée.
 * Reconnaissance par NOM de classe / de touche : aucune classe d'Apotheosis chargée ici.
 */
public final class PaliersClient {
    private PaliersClient() {}

    private static final Set<String> ECRANS = Set.of(
            "dev.shadowsoffire.apotheosis.client.WorldTierSelectScreen",
            "dev.shadowsoffire.apotheosis.client.WorldTierTutorialScreen",
            "dev.shadowsoffire.apotheosis.client.WorldTierDetailScreen");
    private static final String TOUCHE = "key.apotheosis.open_world_tier_select";
    private static int compteur = 0;

    public static void ouverture(ScreenEvent.Opening e) {
        if (e.getNewScreen() != null && ECRANS.contains(e.getNewScreen().getClass().getName())) e.setCanceled(true);
    }

    public static void tick(ClientTickEvent.Post e) {
        if (++compteur < 100) return;
        compteur = 0;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options == null) return;
        for (KeyMapping k : mc.options.keyMappings) {
            if (!TOUCHE.equals(k.getName()) || k.isUnbound()) continue;
            k.setKeyModifierAndCode(KeyModifier.NONE, InputConstants.UNKNOWN);
            KeyMapping.resetMapping();
            mc.options.save();
            SurviePotes.LOG.info("Survie entre potes : touche « choix du palier du monde » d'Apotheosis détachée (palier imposé par le serveur)");
        }
    }
}
