package fr.survie.potes.magie;

import io.redspace.ironsspellbooks.api.config.DefaultConfig;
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
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * « Invocation : destrier squelette » (école du Sang). Copie de SummonHorseSpell d'Iron's 3.16.4 (mêmes coût, puissance,
 * incantation longue 1 s, recharge 20 s, niv. max 5, 2 lancers : le 2e renvoie la monture, durée 10 min), avec :
 * rareté minimum Peu commun, vie 10 × P, vitesse 0,264 × P (+20 % par rapport au cheval spectral), saut 0,4 × P (P = puissance/100),
 * et un prix du sang : le lancer qui invoque coûte 1 cœur (2 PV, dégâts magiques qui ne peuvent pas tuer ; rien en Créatif).
 */
public class SortDestrierSquelette extends AbstractSpell {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("survie_potes", "summon_skeleton_horse");
    static final int DUREE = 12000;  // 10 min, comme le cheval d'Iron's
    static final float PRIX_DU_SANG = 2.0F;
    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.UNCOMMON)
            .setSchoolResource(SchoolRegistry.BLOOD_RESOURCE)
            .setMaxLevel(5)
            .setCooldownSeconds(20.0)
            .build();

    public SortDestrierSquelette() {
        this.manaCostPerLevel = 2;
        this.baseSpellPower = 85;
        this.spellPowerPerLevel = 15;
        this.castTime = 20;
        this.baseManaCost = 50;
    }

    @Override public CastType getCastType() { return CastType.LONG; }
    @Override public DefaultConfig getDefaultConfig() { return defaultConfig; }
    @Override public ResourceLocation getSpellResource() { return ID; }
    @Override public Optional<SoundEvent> getCastStartSound() { return Optional.of(SoundEvents.ILLUSIONER_PREPARE_MIRROR); }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.of(SoundEvents.SKELETON_HORSE_AMBIENT); }
    @Override public ICastDataSerializable getEmptyCastData() { return new SummonedEntitiesCastData(); }
    @Override public int getRecastCount(int spellLevel, @Nullable LivingEntity entity) { return 2; }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        float p = getSpellPower(spellLevel, caster) / 100.0F;
        return List.of(
                Component.translatable("ui.survie_potes.destrier.vie", Utils.stringTruncation(vie(p), 1)),
                Component.translatable("ui.survie_potes.destrier.vitesse", Utils.stringTruncation(vitesse(p) * 42.16, 1)),
                Component.translatable("ui.survie_potes.destrier.prix_du_sang"));
    }

    @Override
    public void onRecastFinished(ServerPlayer player, RecastInstance recast, RecastResult result, ICastDataSerializable data) {
        if (SummonManager.recastFinishedHelper(player, recast, result, data)) super.onRecastFinished(player, recast, result, data);
    }

    @Override
    public void onCast(Level world, int spellLevel, LivingEntity entity, CastSource castSource, MagicData magicData) {
        PlayerRecasts recasts = magicData.getPlayerRecasts();
        if (!recasts.hasRecastForSpell(this)) {
            SummonedEntitiesCastData data = new SummonedEntitiesCastData();
            Vec3 spawn = entity.position();  // comme Iron's : la monture apparaît sur le lanceur
            DestrierSquelette destrier = new DestrierSquelette(world);
            destrier.setOwnerUUID(entity.getUUID());
            destrier.setPos(spawn);
            setAttributes(destrier, getSpellPower(spellLevel, entity) / 100.0F);
            DestrierSquelette creature = (DestrierSquelette) NeoForge.EVENT_BUS
                    .post(new SpellSummonEvent<>(entity, destrier, ID, spellLevel)).getCreature();
            world.addFreshEntity(creature);
            SummonManager.initSummon(entity, creature, DUREE, data);
            DestrierSquelette.nuageDeSang(world, creature.getX(), creature.getY(), creature.getZ());
            prixDuSang(entity);
            recasts.addRecast(new RecastInstance(getSpellId(), spellLevel, getRecastCount(spellLevel, entity), DUREE, castSource, data), magicData);
        }
        super.onCast(world, spellLevel, entity, castSource, magicData);
    }

    /** 1 cœur (2 PV) de dégâts magiques, jamais mortel : à 2 PV ou moins, la vie descend à 1 PV au plus. Rien en Créatif. */
    static void prixDuSang(LivingEntity lanceur) {
        if (lanceur instanceof Player p && p.getAbilities().instabuild) return;
        if (lanceur.getHealth() > PRIX_DU_SANG) {
            lanceur.invulnerableTime = 0;  // pas « absorbé » par l'invulnérabilité d'un coup reçu juste avant
            lanceur.hurt(lanceur.damageSources().magic(), PRIX_DU_SANG);
        } else if (lanceur.getHealth() > 1.0F) {
            lanceur.setHealth(1.0F);
        }
    }

    static float vie(float p) { return 10.0F * p; }
    static float vitesse(float p) { return 0.264F * p; }

    private void setAttributes(AbstractHorse horse, float p) {
        float speed = vitesse(p);
        float jump = 0.4F * p;
        float health = vie(p);
        int safeFall = 6 + (int) ((jump - 0.2F) * 3.0F);  // formule d'Iron's
        horse.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(speed);
        horse.getAttribute(Attributes.JUMP_STRENGTH).setBaseValue(jump);
        horse.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        horse.getAttribute(Attributes.SAFE_FALL_DISTANCE).setBaseValue(safeFall);
        horse.setHealth(health);
    }
}
