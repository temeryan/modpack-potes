package fr.survie.potes.runes.client;

import fr.survie.potes.runes.Runes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** CLIENT : écran de la table et rendu des runes qui flottent au-dessus. */
public final class RunesClient {
    public static void brancher(IEventBus bus) {
        bus.addListener((RegisterMenuScreensEvent e) -> e.register(Runes.TABLE_MENU.get(), EcranTableRunes::new));
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerBlockEntityRenderer(Runes.TABLE_ENTITE.get(), RenduTableRunes::new));
        bus.addListener((net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent e) -> e.registerSpriteSet(Runes.PARTICULE_RUNE.get(), ParticuleRune.Fabrique::new));
    }

    private RunesClient() {}
}
