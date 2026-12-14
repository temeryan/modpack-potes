package fr.survie.potes.benedictions;

import fr.survie.potes.Reglages;
import fr.survie.potes.SurviePotes;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Les 3 bénédictions de COMBAT d'Ancient Remnants, refaites ici (décision du créateur 2026-12-14, option B).
 * Le code d'origine ne fait rien (il teste « Holder instanceof BlessingEffect », toujours faux) ; il est en plus
 * neutralisé par BenedictionsRemnantsMixin pour qu'une future version corrigée ne s'ajoute pas à la nôtre.
 * On lit seulement l'effet que le mod pose sur le joueur (ancient_remnants:hunter_instincts / warrior_wrath / sentinel_aegis).
 *
 * - Chasseur : tirs (tag minecraft:is_projectile : flèches, tridents…, pas les sorts) → bonus selon la distance.
 * - Guerrier : coups au corps à corps (player_attack / mob_attack, pas les sorts) → bonus selon les monstres hostiles autour.
 *   Ces deux bonus s'appliquent AU DÉBUT des dégâts (LivingIncomingDamageEvent) : l'armure, les enchantements et
 *   Apothic Attributes réduisent ensuite le coup bonifié, comme un bonus de dégâts normal.
 * - Sentinelle : réduction en % des dégâts subis selon la vie restante, à la FIN (LivingDamageEvent.Pre, après armure,
 *   Protection, Résistance et la formule d'armure d'Apothic Attributes, avant l'absorption) → la réduction annoncée est exacte.
 *   Pas sur les dégâts qui ignorent l'invulnérabilité (vide, /kill).
 */
public final class Benedictions {
    static final ResourceLocation ID_CHASSEUR = ResourceLocation.fromNamespaceAndPath("ancient_remnants", "hunter_instincts");
    static final ResourceLocation ID_GUERRIER = ResourceLocation.fromNamespaceAndPath("ancient_remnants", "warrior_wrath");
    static final ResourceLocation ID_SENTINELLE = ResourceLocation.fromNamespaceAndPath("ancient_remnants", "sentinel_aegis");

    private static boolean resolu;
    private static Holder<MobEffect> chasseur, guerrier, sentinelle;

    private Benedictions() {}

    public static void brancher() {
        NeoForge.EVENT_BUS.addListener(Benedictions::degatsInfliges);
        NeoForge.EVENT_BUS.addListener(Benedictions::degatsSubis);
        SurviePotes.LOG.info("Survie entre potes : bénédictions de combat d'Ancient Remnants refaites (Chasseur, Guerrier, Sentinelle)");
    }

    private static void resoudre() {
        if (resolu) return;
        chasseur = BuiltInRegistries.MOB_EFFECT.getHolder(ID_CHASSEUR).orElse(null);
        guerrier = BuiltInRegistries.MOB_EFFECT.getHolder(ID_GUERRIER).orElse(null);
        sentinelle = BuiltInRegistries.MOB_EFFECT.getHolder(ID_SENTINELLE).orElse(null);
        resolu = true;
        if (chasseur == null || guerrier == null || sentinelle == null)
            SurviePotes.LOG.error("Survie entre potes : effet(s) d'Ancient Remnants introuvable(s) (chasseur={}, guerrier={}, sentinelle={}) : bénédiction(s) inactive(s)",
                    chasseur != null, guerrier != null, sentinelle != null);
    }

    private static boolean a(LivingEntity e, Holder<MobEffect> effet) {
        return effet != null && e.hasEffect(effet);
    }

    /** Dégâts de sort (Iron's Spells et ses extensions) : jamais bonifiés par le Chasseur ni le Guerrier. */
    static boolean estSort(DamageSource src) {
        if (src.getClass().getName().endsWith("SpellDamageSource")) return true;
        return src.typeHolder().unwrapKey().map(k -> "irons_spellbooks".equals(k.location().getNamespace())).orElse(false);
    }

    static boolean estTir(DamageSource src) {
        return src.is(DamageTypeTags.IS_PROJECTILE) && !estSort(src);
    }

    static boolean estCorpsACorps(DamageSource src, LivingEntity attaquant) {
        return src.getDirectEntity() == attaquant
                && (src.is(DamageTypes.PLAYER_ATTACK) || src.is(DamageTypes.MOB_ATTACK) || src.is(DamageTypes.MOB_ATTACK_NO_AGGRO))
                && !estSort(src);
    }

    /** Monstres hostiles vivants dans une boîte de 12 blocs autour de l'attaquant (comme l'original), sans ses alliés (invocations). */
    static int monstresAutour(LivingEntity attaquant) {
        return attaquant.level().getEntitiesOfClass(LivingEntity.class, attaquant.getBoundingBox().inflate(Courbes.GUERRIER_RAYON),
                m -> m instanceof Enemy && m != attaquant && m.isAlive() && !m.isAlliedTo(attaquant) && !attaquant.isAlliedTo(m)).size();
    }

    private static void degatsInfliges(LivingIncomingDamageEvent e) {
        LivingEntity victime = e.getEntity();
        if (victime.level().isClientSide() || !Reglages.BENEDICTIONS_ACTIVER.get()) return;
        DamageSource src = e.getSource();
        if (!(src.getEntity() instanceof LivingEntity attaquant) || attaquant == victime) return;
        float degats = e.getAmount();
        if (degats <= 0) return;
        resoudre();
        double bonus = 0;
        if (a(attaquant, chasseur) && estTir(src)) {
            bonus = Courbes.chasseur(attaquant.distanceTo(victime), Reglages.CHASSEUR_MAX.get() / 100.0);
        } else if (a(attaquant, guerrier) && estCorpsACorps(src, attaquant)) {
            bonus = Courbes.guerrier(monstresAutour(attaquant), Reglages.GUERRIER_MAX.get() / 100.0);
        }
        if (bonus > 0) e.setAmount((float) (degats * (1.0 + bonus)));
    }

    private static void degatsSubis(LivingDamageEvent.Pre e) {
        LivingEntity victime = e.getEntity();
        if (victime.level().isClientSide() || !Reglages.BENEDICTIONS_ACTIVER.get()) return;
        float degats = e.getNewDamage();
        if (degats <= 0 || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        resoudre();
        if (!a(victime, sentinelle)) return;
        double reduction = Courbes.sentinelle(victime.getHealth() / victime.getMaxHealth(), Reglages.SENTINELLE_MAX.get() / 100.0);
        if (reduction > 0) e.setNewDamage((float) (degats * (1.0 - reduction)));
    }
}
