package fr.survie.potes.runes.vampire;

import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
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
 * Quatrième sort RUNIQUE : « Aspect vampirique » (Sang), sur la table avec Dévorer au niveau max + Lien (haut), Néant (droite),
 * Voile (bas), Cycle (gauche). Instantané, 20 mana ; relancer = l'éteindre. Voir {@link Vampires}.
 */
public class SortAspectVampirique extends AbstractSpell {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("survie_potes", "aspect_vampirique");
    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.LEGENDARY).setSchoolResource(SchoolRegistry.BLOOD_RESOURCE).setMaxLevel(1)
            .setCooldownSeconds(0.0).setAllowCrafting(false).build();

    public SortAspectVampirique() { manaCostPerLevel = 0; baseSpellPower = 1; spellPowerPerLevel = 0; castTime = 0; baseManaCost = 20; }

    @Override public CastType getCastType() { return CastType.INSTANT; }
    @Override public DefaultConfig getDefaultConfig() { return defaultConfig; }
    @Override public ResourceLocation getSpellResource() { return ID; }
    @Override public boolean allowLooting() { return false; }
    @Override public boolean requiresLearning() { return true; }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.of(SoundEvents.WARDEN_HEARTBEAT); }

    @Override
    public List<MutableComponent> getUniqueInfo(int lvl, LivingEntity caster) {
        double ps = caster == null ? 1 : Vampires.puissance(caster);
        return List.of(Component.translatable("ui.survie_potes.vampire.vitesse", Utils.stringTruncation(Vampires.vitesse(ps) * 100, 0)),
                Component.translatable("ui.survie_potes.vampire.vol", Utils.stringTruncation(Vampires.volDeVie(ps) * 100, 0)),
                Component.translatable("ui.survie_potes.vampire.sens", Utils.stringTruncation(Vampires.rayon(ps), 0)),
                Component.translatable("ui.survie_potes.vampire.entretien", Utils.stringTruncation(Vampires.cout(ps), 0)),
                Component.translatable("ui.survie_potes.vampire.runique"));
    }

    @Override
    public boolean checkPreCastConditions(Level level, int lvl, LivingEntity e, MagicData md) {
        if (!level.isClientSide && e instanceof ServerPlayer p && Vampires.actif(p)) { Vampires.desactiver(p, true); return false; }
        return super.checkPreCastConditions(level, lvl, e, md);
    }

    @Override
    public void onCast(Level level, int lvl, LivingEntity e, CastSource src, MagicData md) {
        if (!level.isClientSide && e instanceof ServerPlayer p) Vampires.activer(p);
        super.onCast(level, lvl, e, src, md);
    }
}
