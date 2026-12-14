package fr.survie.potes.magie;

import fr.survie.potes.SurviePotes;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.config.SpellConfigManager;
import io.redspace.ironsspellbooks.api.config.SpellConfigParameter;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.api.events.SpellSummonEvent;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.ICastDataSerializable;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.PlayerRecasts;
import io.redspace.ironsspellbooks.capabilities.magic.RecastInstance;
import io.redspace.ironsspellbooks.capabilities.magic.RecastResult;
import io.redspace.ironsspellbooks.capabilities.magic.SummonManager;
import io.redspace.ironsspellbooks.capabilities.magic.SummonedEntitiesCastData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * « Invocation : Aptrgangr » (école de Glace). Invoque UN Aptrgangr allié : la créature de Cataclysm Spellbooks
 * {@code cataclysm_spellbooks:summoned_aptrgangr} (celle de son sort « Conjurer des serfs »), prise par son identifiant
 * dans le registre (aucune classe de Cataclysm ni de Cataclysm Spellbooks n'est chargée par notre code). Sort enregistré
 * seulement si Cataclysm Spellbooks est installé (MagieIrons).
 * Calqué sur « Conjurer : Kobolédiator » (Cataclysm Spellbooks) : incantation longue 4 s, 10 min, recharge 200 s, rareté
 * minimum Légendaire, 2 lancers (le 2e le renvoie via SummonManager) → un seul Aptrgangr à la fois par lanceur, ligne
 * d'école colorée + nombre d'invocations ; mana 250 + 20 par niveau. Différence : 5 niveaux (le Kobolédiator en a 1).
 * Puissance (getSpellPower d'Iron's : niveau × spell_power × ice_spell_power) : vie et attaque = puissance / 100 ×
 * l'Aptrgangr sauvage (160 PV, 18 d'attaque) ; sans équipement 60 % (niv. 1) → 100 % (niv. 5). Posées par un modificateur
 * d'attribut permanent (gardé à la sauvegarde) qui ramène la valeur réelle au chiffre voulu. Les dégâts qu'il inflige sont
 * en plus multipliés par summon_damage du lanceur (gestionnaire de dégâts d'Iron's, comme toute invocation IMagicSummon).
 * Ciblage : InvocationsLoyales retire ses buts d'origine (il n'attaque pas les autres joueurs).
 */
public class SortAptrgangr extends AbstractSpell {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("survie_potes", "summon_aptrgangr");
    public static final ResourceLocation CREATURE = ResourceLocation.fromNamespaceAndPath("cataclysm_spellbooks", "summoned_aptrgangr");
    static final ResourceLocation MODIF_VIE = ResourceLocation.fromNamespaceAndPath("survie_potes", "sort_aptrgangr_vie");
    static final ResourceLocation MODIF_ATTAQUE = ResourceLocation.fromNamespaceAndPath("survie_potes", "sort_aptrgangr_attaque");
    static final int COULEUR_GLACE = 13695487;  // couleur de l'école de Glace d'Iron's (SchoolRegistry.ICE)
    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.LEGENDARY)
            .setSchoolResource(SchoolRegistry.ICE_RESOURCE)
            .setMaxLevel(StatsAptrgangr.NIVEAU_MAX)
            .setCooldownSeconds(200.0)
            .build();

    public SortAptrgangr() {
        this.manaCostPerLevel = 20;
        this.baseManaCost = 250;
        this.baseSpellPower = StatsAptrgangr.PUISSANCE_BASE;
        this.spellPowerPerLevel = StatsAptrgangr.PUISSANCE_PAR_NIVEAU;
        this.castTime = 80;  // 4 s
    }

    @Override public CastType getCastType() { return CastType.LONG; }
    @Override public DefaultConfig getDefaultConfig() { return defaultConfig; }
    @Override public ResourceLocation getSpellResource() { return ID; }
    @Override public Optional<SoundEvent> getCastStartSound() { return Optional.of(SoundEvents.EVOKER_PREPARE_SUMMON); }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.of(SoundEvents.EVOKER_CAST_SPELL); }
    @Override public ICastDataSerializable getEmptyCastData() { return new SummonedEntitiesCastData(); }
    @Override public int getRecastCount(int spellLevel, @Nullable LivingEntity entity) { return 2; }

    /**
     * Même formule qu'Iron's (niveau × spell_power × puissance de l'école × config), comme le Kobolédiator qui y multiplie
     * son attribut « spécifié ». La puissance de glace est lue directement (getAttribute) : le chemin d'Iron's
     * (SchoolType.getPowerFor → hasAttribute) rend 1 sur les créatures de ce pack (mesuré : l'ours polaire d'Iron's ignore aussi
     * ice_spell_power sur un villageois), alors que spell_power compte.
     */
    @Override
    public float getSpellPower(int spellLevel, @Nullable Entity source) {
        double sorts = 1.0, glace = 1.0;
        if (source instanceof LivingEntity le) {
            sorts = valeur(le, AttributeRegistry.SPELL_POWER);
            glace = valeur(le, AttributeRegistry.ICE_SPELL_POWER);
        }
        float config = SpellConfigManager.getSpellConfigValue(this, SpellConfigParameter.POWER_MULTIPLIER).floatValue();
        return (float) ((baseSpellPower + spellPowerPerLevel * (spellLevel - 1)) * sorts * glace * config);
    }

    private static double valeur(LivingEntity le, Holder<Attribute> attribut) {
        AttributeInstance a = le.getAttribute(attribut);
        return a == null ? 1.0 : a.getValue();
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        float p = getSpellPower(spellLevel, caster);
        return List.of(
                Component.translatable("ui.survie_potes.sort_de_glace").withColor(COULEUR_GLACE),
                Component.translatable("ui.survie_potes.type_invocation").withColor(0xC9A0FF), // les « dégâts des invocations » d'Iron's s'appliquent
                Component.translatable("ui.irons_spellbooks.summon_count", 1),
                Component.translatable("ui.survie_potes.aptrgangr.puissance", Math.round(p)),
                Component.translatable("ui.survie_potes.aptrgangr.vie", Utils.stringTruncation(StatsAptrgangr.vie(p), 1)),
                Component.translatable("ui.survie_potes.aptrgangr.attaque", Utils.stringTruncation(StatsAptrgangr.attaque(p), 1)),
                Component.translatable("ui.survie_potes.aptrgangr.duree", StatsAptrgangr.DUREE / 1200));
    }

    @Override
    public void onRecastFinished(ServerPlayer player, RecastInstance recast, RecastResult result, ICastDataSerializable data) {
        if (SummonManager.recastFinishedHelper(player, recast, result, data)) super.onRecastFinished(player, recast, result, data);
    }

    @Override
    public void onCast(Level world, int spellLevel, LivingEntity entity, CastSource castSource, MagicData magicData) {
        PlayerRecasts recasts = magicData.getPlayerRecasts();
        if (!recasts.hasRecastForSpell(this)) {
            Mob aptrgangr = creer(world);
            if (aptrgangr != null) {
                SummonedEntitiesCastData data = new SummonedEntitiesCastData();
                aptrgangr.moveTo(position(world, entity, aptrgangr), entity.getYRot(), 0.0F);
                aptrgangr.setYHeadRot(entity.getYRot());
                aptrgangr.setYBodyRot(entity.getYRot());
                appliquerPuissance(aptrgangr, getSpellPower(spellLevel, entity));
                Entity creature = NeoForge.EVENT_BUS.post(new SpellSummonEvent<>(entity, aptrgangr, ID, spellLevel)).getCreature();
                world.addFreshEntity(creature);
                SummonManager.initSummon(entity, creature, StatsAptrgangr.DUREE, data);
                if (world instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.SNOWFLAKE, creature.getX(), creature.getY() + 1.4, creature.getZ(), 80, 0.8, 1.2, 0.8, 0.04);
                    sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, creature.getX(), creature.getY() + 0.2, creature.getZ(), 25, 0.7, 0.1, 0.7, 0.02);
                }
                recasts.addRecast(new RecastInstance(getSpellId(), spellLevel, getRecastCount(spellLevel, entity),
                        StatsAptrgangr.DUREE, castSource, data), magicData);
            }
        }
        super.onCast(world, spellLevel, entity, castSource, magicData);
    }

    @Nullable
    private static Mob creer(Level world) {
        Optional<EntityType<?>> type = BuiltInRegistries.ENTITY_TYPE.getOptional(CREATURE);
        Entity e = type.map(t -> t.create(world)).orElse(null);
        if (e instanceof Mob m) return m;
        if (e != null) e.discard();
        SurviePotes.LOG.warn("Survie entre potes : créature {} introuvable, sort « Invocation : Aptrgangr » sans effet", CREATURE);
        return null;
    }

    /** 2 blocs devant le lanceur si la place est libre, sinon sur lui (comme le cheval d'Iron's). */
    private static Vec3 position(Level world, LivingEntity lanceur, Mob m) {
        Vec3 devant = lanceur.position().add(Vec3.directionFromRotation(0.0F, lanceur.getYRot()).scale(2.0));
        return world.noCollision(m, m.getDimensions(m.getPose()).makeBoundingBox(devant)) ? devant : lanceur.position();
    }

    /** Vie et attaque ramenées à puissance / 100 × l'Aptrgangr sauvage, quelle que soit la valeur de départ de la créature. */
    static void appliquerPuissance(Mob m, double puissance) {
        poser(m, Attributes.MAX_HEALTH, MODIF_VIE, StatsAptrgangr.vie(puissance));
        poser(m, Attributes.ATTACK_DAMAGE, MODIF_ATTAQUE, StatsAptrgangr.attaque(puissance));
        m.setHealth(m.getMaxHealth());
    }

    private static void poser(Mob m, Holder<Attribute> attribut, ResourceLocation id, double voulu) {
        AttributeInstance a = m.getAttribute(attribut);
        if (a == null) return;
        a.removeModifier(id);
        double ecart = voulu - a.getValue();
        if (Math.abs(ecart) > 1e-6) a.addPermanentModifier(new AttributeModifier(id, ecart, AttributeModifier.Operation.ADD_VALUE));
    }
}
