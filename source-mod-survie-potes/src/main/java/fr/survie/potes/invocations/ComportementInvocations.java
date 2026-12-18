package fr.survie.potes.invocations;

import io.redspace.ironsspellbooks.entity.mobs.IMagicSummon;
import io.redspace.ironsspellbooks.entity.mobs.goals.GenericFollowOwnerGoal;
import io.redspace.ironsspellbooks.entity.mobs.goals.GenericProtectOwnerTargetGoal;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;

/**
 * Comportement des invocations de Cataclysm Spellbooks, aligné sur les invocations d'Iron's (zombies du sort de Sang…),
 * créateur 2026-12-18 (« il nous suit au lieu d'attaquer ») :
 *  - « suivre le maître » était à la priorité 3, AVANT « marcher vers la cible » (4) des monstres Cataclysm → l'invocation
 *    revenait vers le joueur au lieu d'aller au contact. On la remet en priorité faible (6), et la balade au hasard
 *    passe après (8), comme chez Iron's (suivre 7, balade 8) ;
 *  - il manquait « protéger le maître » (GenericProtectOwnerTargetGoal d'Iron's) : attaquer les monstres qui visent le
 *    joueur ou ses invocations, avant qu'ils frappent. Ajouté en ciblage priorité 5, comme les zombies d'Iron's.
 * Classe chargée seulement pour une entité de cataclysm_spellbooks (donc Iron's est forcément là).
 */
final class ComportementInvocations {
    private ComportementInvocations() {}

    /** @return nombre de buts déplacés ou ajoutés */
    static int aligner(Mob m) {
        if (!(m instanceof IMagicSummon invocation)) return 0;
        int n = 0;
        List<Goal> suivre = new ArrayList<>(), balade = new ArrayList<>();
        for (WrappedGoal w : m.goalSelector.getAvailableGoals()) {
            if (w.getGoal() instanceof GenericFollowOwnerGoal && w.getPriority() != 6) suivre.add(w.getGoal());
            else if (w.getGoal() instanceof RandomStrollGoal && w.getPriority() < 8) balade.add(w.getGoal());
        }
        for (Goal g : suivre) { m.goalSelector.removeGoal(g); m.goalSelector.addGoal(6, g); n++; }
        for (Goal g : balade) { m.goalSelector.removeGoal(g); m.goalSelector.addGoal(8, g); n++; }
        boolean protege = m.targetSelector.getAvailableGoals().stream().anyMatch(w -> w.getGoal() instanceof GenericProtectOwnerTargetGoal);
        if (!protege) { m.targetSelector.addGoal(5, new GenericProtectOwnerTargetGoal(m, invocation::getSummoner)); n++; }
        return n;
    }
}
