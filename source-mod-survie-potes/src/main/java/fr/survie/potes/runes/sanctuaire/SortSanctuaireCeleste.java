package fr.survie.potes.runes.sanctuaire;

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
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Premier sort RUNIQUE : « Sanctuaire céleste » (Sacré), obtenu sur la table des runes avec un parchemin d'Ailes d'ange au niveau
 * max + Zénith, Gravité, Souffle, Aube. Incantation 1,5 s, 40 mana : pose un cercle (C4 « Constellation ») là où l'on vise
 * (24 blocs max, sinon sous ses pieds). Relancer le sort l'éteint (sans coût). Règles des sorts runiques : mana par seconde
 * (voir {@link Sanctuaires}), seule la puissance de l'école compte. Jamais dans le butin, jamais fabriqué ailleurs que sur la table.
 */
public class SortSanctuaireCeleste extends AbstractSpell {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("survie_potes", "sanctuaire_celeste");
    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.LEGENDARY)
            .setSchoolResource(SchoolRegistry.HOLY_RESOURCE)
            .setMaxLevel(1)
            .setCooldownSeconds(0.0)     // la recharge de 20 s est posée à la FIN de la zone (Sanctuaires.fermer)
            .setAllowCrafting(false)
            .build();

    public SortSanctuaireCeleste() {
        this.manaCostPerLevel = 0;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 30;
        this.baseManaCost = 40;
    }

    @Override public CastType getCastType() { return CastType.LONG; }
    @Override public DefaultConfig getDefaultConfig() { return defaultConfig; }
    @Override public ResourceLocation getSpellResource() { return ID; }
    @Override public boolean allowLooting() { return false; }
    /** Sort runique : il faut sa PREMIÈRE PAGE (Notes de savoir runique) pour le lancer — comme les sorts indicibles d'Iron's. */
    @Override public boolean requiresLearning() { return true; }
    @Override public Optional<SoundEvent> getCastStartSound() { return Optional.of(SoundEvents.AMETHYST_BLOCK_RESONATE); }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.of(SoundEvents.AMETHYST_BLOCK_CHIME); }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        float r = caster == null ? 10 : Sanctuaires.rayon(caster);
        return List.of(
                Component.translatable("ui.survie_potes.sanctuaire.zone", Utils.stringTruncation(r, 1), Utils.stringTruncation(2 * r, 1)),
                Component.translatable("ui.survie_potes.sanctuaire.entretien", Utils.stringTruncation(Sanctuaires.entretien(r), 1)),
                Component.translatable("ui.survie_potes.sanctuaire.invites", Utils.stringTruncation(Sanctuaires.PAR_INVITE, 0)),
                Component.translatable("ui.survie_potes.sanctuaire.runique"));
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData md) {
        if (!level.isClientSide && entity instanceof ServerPlayer p && Sanctuaires.actif(p)) {
            Sanctuaires.fermer(p, true);   // relancer = éteindre
            return false;
        }
        return super.checkPreCastConditions(level, spellLevel, entity, md);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource src, MagicData md) {
        if (!level.isClientSide && entity instanceof ServerPlayer p) {
            HitResult hr = p.pick(24.0, 1.0F, false);
            Vec3 c = p.position();
            if (hr instanceof BlockHitResult b && hr.getType() == HitResult.Type.BLOCK) {
                c = b.getDirection() == Direction.UP ? b.getLocation() : Vec3.atBottomCenterOf(b.getBlockPos().above());
            }
            Sanctuaires.ouvrir(p, c);
        }
        super.onCast(level, spellLevel, entity, src, md);
    }
}
