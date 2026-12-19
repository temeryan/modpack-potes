package fr.survie.potes.runes.teleportation;

import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/**
 * Deuxième sort RUNIQUE : « Téléportation runique » (Ender), obtenu sur la table avec un parchemin de Téléportation au niveau
 * max + Passage, Voile, Nexus, Infini, Lien, Flux. Sort CANALISÉ (touche maintenue, 60 s au plus) : tout est géré par
 * {@link Charges} (mana par seconde croissant, distance, obstacles, annulations). Recharge 15 s. Jamais dans le butin.
 */
public class SortTeleportationRunique extends AbstractSpell {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("survie_potes", "teleportation_runique");
    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.LEGENDARY)
            .setSchoolResource(SchoolRegistry.ENDER_RESOURCE)
            .setMaxLevel(1)
            .setCooldownSeconds(15.0)
            .setAllowCrafting(false)
            .build();

    public SortTeleportationRunique() {
        this.manaCostPerLevel = 0;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 1200;          // 60 s de charge au plus
        this.baseManaCost = 0;         // le mana est pris chaque tick par Charges
    }

    @Override public CastType getCastType() { return CastType.CONTINUOUS; }
    @Override public DefaultConfig getDefaultConfig() { return defaultConfig; }
    @Override public ResourceLocation getSpellResource() { return ID; }
    @Override public boolean allowLooting() { return false; }
    /** Sort runique : il faut sa PREMIÈRE PAGE (Notes de savoir runique) pour le lancer — comme les sorts indicibles d'Iron's. */
    @Override public boolean requiresLearning() { return true; }
    @Override public Optional<SoundEvent> getCastStartSound() { return Optional.of(SoundEvents.PORTAL_AMBIENT); }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        double ender = caster == null ? 1.0 : caster.getAttributeValue(AttributeRegistry.ENDER_SPELL_POWER);
        return List.of(
                Component.translatable("ui.survie_potes.teleportation.distance", Utils.stringTruncation(12 * ender, 1)),
                Component.translatable("ui.survie_potes.teleportation.mana"),
                Component.translatable("ui.survie_potes.teleportation.runique"));
    }

    @Override
    public void onServerCastTick(Level level, int spellLevel, LivingEntity entity, MagicData md) {
        if (entity instanceof ServerPlayer p) Charges.tick(p);
        super.onServerCastTick(level, spellLevel, entity, md);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource src, MagicData md) {
        super.onCast(level, spellLevel, entity, src, md);   // rien ici : la téléportation part au relâchement
    }

    @Override
    public void onServerCastComplete(Level level, int spellLevel, LivingEntity entity, MagicData md, boolean annule) {
        if (entity instanceof ServerPlayer p) Charges.fin(p);
        super.onServerCastComplete(level, spellLevel, entity, md, annule);
    }
}
