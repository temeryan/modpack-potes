package fr.survie.potes.magie;

import fr.survie.potes.SurviePotes;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/**
 * Nos sorts pour Iron's Spells 'n Spellbooks. Classe touchée SEULEMENT si Iron's est installé (ModList.isLoaded) :
 * sans Iron's, rien n'est enregistré (ni sort, ni créature) et aucune classe d'Iron's n'est chargée.
 */
public final class MagieIrons {
    private static final DeferredRegister<AbstractSpell> SORTS = DeferredRegister.create(SpellRegistry.SPELL_REGISTRY_KEY, SurviePotes.MODID);
    private static final DeferredRegister<EntityType<?>> CREATURES = DeferredRegister.create(Registries.ENTITY_TYPE, SurviePotes.MODID);

    public static final Supplier<AbstractSpell> SORT_DESTRIER_SQUELETTE = SORTS.register("summon_skeleton_horse", SortDestrierSquelette::new);
    public static final DeferredHolder<EntityType<?>, EntityType<DestrierSquelette>> DESTRIER_SQUELETTE = CREATURES.register(
            "summoned_skeleton_horse",
            () -> EntityType.Builder.<DestrierSquelette>of(DestrierSquelette::new, MobCategory.CREATURE)
                    .sized(1.3964844F, 1.6F)   // taille du cheval squelette vanilla
                    .eyeHeight(1.52F)
                    .passengerAttachments(1.31875F)
                    .clientTrackingRange(10)
                    .build("survie_potes:summoned_skeleton_horse"));

    /** « Invocation : Aptrgangr » : seulement si Cataclysm Spellbooks est là (sa créature est réutilisée) ; sinon null. */
    public static final Supplier<AbstractSpell> SORT_APTRGANGR = ModList.get().isLoaded("cataclysm_spellbooks")
            ? SORTS.register("summon_aptrgangr", SortAptrgangr::new) : null;

    /** Premier sort runique (table des runes originelles) : « Sanctuaire céleste », école Sacrée. */
    public static final Supplier<AbstractSpell> SORT_SANCTUAIRE = SORTS.register("sanctuaire_celeste", fr.survie.potes.runes.sanctuaire.SortSanctuaireCeleste::new);

    /** Deuxième sort runique : « Téléportation runique », école de l'Ender (charge maintenue). */
    public static final Supplier<AbstractSpell> SORT_TELEPORTATION = SORTS.register("teleportation_runique", fr.survie.potes.runes.teleportation.SortTeleportationRunique::new);

    /** Troisième sort runique : « Jardin d'Ygg », école de la Nature (cercle de confort au-dessus de la base). */
    public static final Supplier<AbstractSpell> SORT_YGG = SORTS.register("jardin_ygg", fr.survie.potes.runes.ygg.SortJardinYgg::new);

    /** Quatrième sort runique : « Aspect vampirique », école du Sang (vitesse, vol de vie, sens du sang, vision nocturne). */
    public static final Supplier<AbstractSpell> SORT_VAMPIRE = SORTS.register("aspect_vampirique", fr.survie.potes.runes.vampire.SortAspectVampirique::new);

    private MagieIrons() {}

    public static void brancher(IEventBus bus) {
        SORTS.register(bus);
        CREATURES.register(bus);
        bus.addListener(MagieIrons::attributs);
        if (FMLEnvironment.dist.isClient()) bus.addListener(fr.survie.potes.magie.client.RenduDestrier::enregistrer);
        SurviePotes.LOG.info("Survie entre potes : sort « Invocation : destrier squelette » ajouté à Iron's Spells");
        if (SORT_APTRGANGR != null) SurviePotes.LOG.info("Survie entre potes : sort « Invocation : Aptrgangr » ajouté à Iron's Spells");
        else SurviePotes.LOG.info("Survie entre potes : sort « Invocation : Aptrgangr » inactif (Cataclysm Spellbooks absent)");
    }

    private static void attributs(EntityAttributeCreationEvent e) {
        e.put(DESTRIER_SQUELETTE.get(), DestrierSquelette.attributs().build());
    }
}
