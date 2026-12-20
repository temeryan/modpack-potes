package fr.survie.potes.runes.ygg;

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
 * Troisième sort RUNIQUE : « Jardin d'Ygg » (Nature), sur la table avec Peau de Chêne au niveau max + Ygg (haut), Souffle, Aube,
 * Cycle, Harmonie (pentagone). Rituel de 3 s, 100 mana : le cercle s'ouvre au-dessus du lanceur. Relancer = l'éteindre. Voir {@link Jardins}.
 */
public class SortJardinYgg extends AbstractSpell {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("survie_potes", "jardin_ygg");
    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.LEGENDARY).setSchoolResource(SchoolRegistry.NATURE_RESOURCE).setMaxLevel(1)
            .setCooldownSeconds(0.0).setAllowCrafting(false).build();

    public SortJardinYgg() { manaCostPerLevel = 0; baseSpellPower = 1; spellPowerPerLevel = 0; castTime = 60; baseManaCost = 100; }

    @Override public CastType getCastType() { return CastType.LONG; }
    @Override public DefaultConfig getDefaultConfig() { return defaultConfig; }
    @Override public ResourceLocation getSpellResource() { return ID; }
    @Override public boolean allowLooting() { return false; }
    @Override public boolean requiresLearning() { return true; }
    @Override public Optional<SoundEvent> getCastStartSound() { return Optional.of(SoundEvents.AZALEA_LEAVES_PLACE); }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.of(SoundEvents.AMETHYST_BLOCK_CHIME); }

    @Override
    public List<MutableComponent> getUniqueInfo(int lvl, LivingEntity caster) {
        double pn = caster == null ? 1 : caster.getAttributeValue(AttributeRegistry.NATURE_SPELL_POWER);
        float r = Jardins.rayon(pn);
        return List.of(Component.translatable("ui.survie_potes.ygg.zone", Utils.stringTruncation(r, 0)),
                Component.translatable("ui.survie_potes.ygg.pousse", Utils.stringTruncation(Jardins.pousse(pn), 1)),
                Component.translatable("ui.survie_potes.ygg.elevage", Utils.stringTruncation(Jardins.elevage(pn), 2)),
                Component.translatable("ui.survie_potes.ygg.entretien", Utils.stringTruncation(Jardins.entretien(r), 1)),
                Component.translatable("ui.survie_potes.ygg.runique"));
    }

    @Override
    public boolean checkPreCastConditions(Level level, int lvl, LivingEntity e, MagicData md) {
        if (!level.isClientSide && e instanceof ServerPlayer p && Jardins.actif(p)) { Jardins.fermer(p, true); return false; }
        return super.checkPreCastConditions(level, lvl, e, md);
    }

    @Override
    public void onCast(Level level, int lvl, LivingEntity e, CastSource src, MagicData md) {
        if (!level.isClientSide && e instanceof ServerPlayer p) Jardins.ouvrir(p);
        super.onCast(level, lvl, e, src, md);
    }
}
