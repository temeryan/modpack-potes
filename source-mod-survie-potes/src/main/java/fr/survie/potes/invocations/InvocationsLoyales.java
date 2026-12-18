package fr.survie.potes.invocations;

import fr.survie.potes.Reglages;
import fr.survie.potes.SurviePotes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * Cataclysm Spellbooks 1.1.15 : ses invocations (SummonedKoboleton, SummonedDraugr…) héritent des monstres de Cataclysm,
 * qui posent dans targetSelector « joueur le plus proche » (NearestAttackableTargetGoal) et « riposte » (HurtByTargetGoal).
 * L'addon croit les retirer mais vide goalSelector au lieu de targetSelector : l'invocation attaque donc tout joueur
 * qui n'est pas son invocateur. Ici, à l'arrivée dans le monde (apparition ET rechargement), on retire de targetSelector
 * tout but qui ne vient pas d'Iron's (io.redspace…) : il ne reste que les buts d'Iron's (cible du maître, riposte pour
 * le maître, copie de sa cible), comme pour les invocations d'Iron's.
 */
public final class InvocationsLoyales {
    private static boolean dejaDit;

    private InvocationsLoyales() {}

    public static void arrivee(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide() || !(e.getEntity() instanceof Mob m) || !Reglages.INVOCATIONS_LOYALES.get()) return;
        if (!"cataclysm_spellbooks".equals(BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getNamespace())) return;
        if (!m.getClass().getSimpleName().startsWith("Summoned")) return;
        int[] n = {0};
        m.targetSelector.removeAllGoals(g -> {
            boolean retirer = !g.getClass().getName().startsWith("io.redspace.");
            if (retirer) n[0]++;
            return retirer;
        });
        int aligne = ComportementInvocations.aligner(m);   // suivre en priorité faible + « protéger le maître »
        LivingEntity cible = m.getTarget();
        if (n[0] > 0 && cible instanceof Player) m.setTarget(null);  // cible choisie avant (rechargement) : on repart de zéro
        if (n[0] > 0 && !dejaDit) {  // une fois par lancement : preuve dans le log que la correction agit
            dejaDit = true;
            SurviePotes.LOG.info("Invocations de Cataclysm Spellbooks corrigées (ex. {} : {} ciblage(s) d'origine retiré(s), {} comportement(s) alignés sur Iron's)", m.getType(), n[0], aligne);
        }
    }
}
