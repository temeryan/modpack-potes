package fr.survie.potes.magie;

import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.entity.mobs.IMagicSummon;
import io.redspace.ironsspellbooks.entity.mobs.goals.GenericFollowOwnerGoal;
import io.redspace.ironsspellbooks.util.OwnerHelper;
import io.redspace.ironsspellbooks.util.ParticleHelper;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;

/**
 * Destrier squelette invoqué (sort « Invocation : destrier squelette »). Copie de SummonedHorse d'Iron's (suit son maître,
 * ne se laisse monter que par lui, sellé et apprivoisé, pas de laisse, pas de petits, disparaît à la fin du sort ou au 2e lancer),
 * mais c'est un vrai cheval squelette vanilla : mort-vivant (tag minecraft:undead : soin = dégâts, dégâts instantanés = soin,
 * respire sous l'eau, peu ralenti dans l'eau), sons et apparence du cheval squelette ; jamais de piège ni d'éclairs ; aucun butin ni XP.
 */
public class DestrierSquelette extends SkeletonHorse implements IMagicSummon {
    /** Rouge sang foncé des particules d'apparition / disparition. */
    static final DustParticleOptions SANG = new DustParticleOptions(new Vector3f(0.55f, 0.02f, 0.03f), 1.4f);
    private static final DustParticleOptions SANG_PETIT = new DustParticleOptions(new Vector3f(0.45f, 0.0f, 0.02f), 0.8f);

    public DestrierSquelette(EntityType<? extends SkeletonHorse> type, Level level) {
        super(type, level);
    }

    public DestrierSquelette(Level level) {
        this(MagieIrons.DESTRIER_SQUELETTE.get(), level);
    }

    public static AttributeSupplier.Builder attributs() {  // comme SummonedHorse.prepareAttributes
        return LivingEntity.createLivingAttributes()
                .add(Attributes.MAX_HEALTH, 15.0)
                .add(Attributes.JUMP_STRENGTH, 1.0)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.MOVEMENT_SPEED, 0.35);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new GenericFollowOwnerGoal(this, this::getSummoner, 0.8, 12.0F, 4.0F, false, 32.0F));
        this.goalSelector.addGoal(3, new PanicGoal(this, 0.9));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    /** Jamais de « piège à cheval squelette » (ni à l'apparition, ni en relisant une sauvegarde). */
    @Override
    public void setTrap(boolean piege) {
        super.setTrap(false);
    }

    @Override
    public void openCustomInventoryScreen(Player player) {
    }

    @Override
    public void tick() {
        if (this.level().isClientSide && Utils.random.nextFloat() < 0.12F) {  // fines gouttes rouges (Iron's : enchantement bleu)
            float r = 0.75F;
            Vec3 v = new Vec3(random.nextFloat() * 2 * r - r, random.nextFloat() * 2 * r - r, random.nextFloat() * 2 * r - r);
            this.level().addParticle(SANG_PETIT, getX() + v.x, getY() + v.y + 1.0, getZ() + v.z, 0, -0.02, 0);
        }
        super.tick();
    }

    /** Disparition (2e lancer, fin des 10 min, contre-sort) : nuage rouge sang puis retrait. */
    @Override
    public void onUnSummon() {
        if (!this.level().isClientSide) {
            nuageDeSang(this.level(), getX(), getY(), getZ());
            this.setRemoved(RemovalReason.DISCARDED);
        }
    }

    static void nuageDeSang(Level level, double x, double y, double z) {
        if (!(level instanceof ServerLevel)) return;
        MagicManager.spawnParticles(level, SANG, x, y + 0.8, z, 40, 0.5, 0.7, 0.5, 0.02, false);
        MagicManager.spawnParticles(level, ParticleHelper.BLOOD, x, y + 1.0, z, 20, 0.4, 0.5, 0.4, 0.08, false);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return this.shouldIgnoreDamage(source) ? false : super.hurt(source, amount);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (this.isVehicle()) return super.mobInteract(player, hand);
        if (player == this.getSummoner()) this.doPlayerRide(player);
        else this.makeMad();
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    @Override
    public void die(DamageSource source) {
        this.onDeathHelper();
        super.die(source);
    }

    @Override
    public void onRemovedFromLevel() {
        this.onRemovedHelper(this);
        super.onRemovedFromLevel();
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.setOwnerUUID(OwnerHelper.deserializeOwner(tag));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        OwnerHelper.serializeOwner(tag, this.getOwnerUUID());
    }

    @Override
    public boolean canBeLeashed() { return false; }

    @Override
    protected boolean canParent() { return false; }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob autre) { return null; }

    @Override
    public boolean isSaddled() { return true; }

    @Override
    public boolean isTamed() { return true; }

    /** Aucun butin (pas de table de butin) et pas d'XP. */
    @Override
    public boolean shouldDropExperience() { return false; }
}
