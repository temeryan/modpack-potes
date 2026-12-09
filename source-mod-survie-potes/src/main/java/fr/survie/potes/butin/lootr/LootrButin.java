package fr.survie.potes.butin.lootr;

import fr.survie.potes.Reglages;
import fr.survie.potes.SurviePotes;
import fr.survie.potes.butin.ButinPartage;
import fr.survie.potes.butin.ReductionButin;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import noobanidus.mods.lootr.common.api.BuiltInLootrTypes;
import noobanidus.mods.lootr.common.api.ILootrType;
import noobanidus.mods.lootr.common.api.LootrAPI;
import noobanidus.mods.lootr.common.api.data.ILootrInfoProvider;
import noobanidus.mods.lootr.common.api.data.ILootrSavedData;

/**
 * Branchement sur Lootr (classe chargée seulement si Lootr est installé, via le mixin).
 * Appelé juste après que Lootr a rempli l'inventaire PERSONNEL d'un joueur (LootrSavedData.createInventory),
 * c'est-à-dire une seule fois par joueur et par conteneur, AVANT que Lootr ajoute le joueur aux « ouvreurs ».
 */
public final class LootrButin {
    private LootrButin() {}

    /** Coffres, coffres piégés, tonneaux, boîtes de Shulker, inventaires de structure, wagonnets. Pas les pots, sable/gravier suspects, cadres. */
    static boolean typeConcerne(ILootrInfoProvider provider) {
        ILootrType t = provider.getInfoNewType();
        if (t == null) return true;
        return t != BuiltInLootrTypes.POT && t != BuiltInLootrTypes.SAND && t != BuiltInLootrTypes.GRAVEL
                && t != BuiltInLootrTypes.ITEM_FRAME;
    }

    /** Nombre de joueurs (ou équipes Lootr) DISTINCTS ayant déjà ouvert ce conteneur, sans compter ce joueur. */
    public static int rang(ILootrSavedData data, ServerPlayer joueur) {
        Set<UUID> ouvreurs = data.getActualOpeners();
        if (ouvreurs == null || ouvreurs.isEmpty()) return 0;
        UUID moi = LootrAPI.resolveServerPlayerTeam(joueur);
        int n = 0;
        for (UUID u : ouvreurs) if (!u.equals(moi)) n++;
        return n;
    }

    public static void apresRemplissage(ILootrSavedData data, ILootrInfoProvider provider, ServerPlayer joueur, Container inv) {
        try {
            if (inv == null || joueur == null || !Reglages.ACTIVER.get() || LootrAPI.isFakePlayer(joueur)) return;
            if (!typeConcerne(provider)) return;
            int rang = rang(data, joueur);
            if (rang <= 0) return;
            int pct = ReductionButin.pourcentagePourRang(rang, Reglages.POURCENTAGES.get());
            int retires = ButinPartage.reduire(inv, pct, joueur.getRandom());
            if (retires > 0) {
                ButinPartage.prevenir(joueur, rang, pct);
                SurviePotes.LOG.debug("Butin partagé : {} rang {} → {} % ({} objet(s) retiré(s)) en {}",
                        joueur.getGameProfile().getName(), rang, pct, retires, provider.getInfoPos());
            }
        } catch (Throwable e) {
            // Jamais de plantage à cause de nous : au pire, le joueur garde le butin complet.
            SurviePotes.LOG.error("Butin partagé : erreur, butin laissé intact", e);
        }
    }
}
