package fr.survie.potes;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import fr.survie.potes.butin.ButinPartage;
import fr.survie.potes.quetes.QuiAValide;
import fr.survie.potes.villages.MaisonsVillages;
import fr.survie.potes.villages.Recensement;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** « Survie entre potes » : petites règles propres au modpack : butin partagé (Lootr), maisons d'autres mods dans les villages, « qui a validé » dans le livre de quêtes, sort Iron's « Invocation : destrier squelette », palier du monde Apotheosis selon la dimension, Briquet infernal (verrou du Nether), pages d'information JEI (dont où obtenir chaque objet ; /survie_potes echanges export relève les vrais échanges), zénalite minable seulement avec les Forges de Cataclysm, bénédictions de combat d'Ancient Remnants refaites (plafonnées) + fragments de recherche dans les avant-postes, annonces (boss vaincus, premières fois), récompenses au hasard des quêtes de boss (parchemin, gemme), carte du nid d'améthyste chez le cartographe. */
@Mod(SurviePotes.MODID)
public final class SurviePotes {
    public static final String MODID = "survie_potes";
    public static final Logger LOG = LoggerFactory.getLogger("Survie entre potes");

    public SurviePotes(IEventBus bus, ModContainer mod) {
        mod.registerConfig(ModConfig.Type.COMMON, Reglages.SPEC);
        if (FMLEnvironment.dist.isClient()) {
            // client seulement (jamais chargé sur le serveur dédié) : activer une fois le pack de ressources Better Leaves
            mod.registerConfig(ModConfig.Type.CLIENT, fr.survie.potes.client.FeuillagesUneFois.SPEC);
            NeoForge.EVENT_BUS.addListener(fr.survie.potes.client.FeuillagesUneFois::tick);
            NeoForge.EVENT_BUS.addListener(fr.survie.potes.client.QuetesClient::deconnexion);
            if (ModList.get().isLoaded("ftbquests")) bus.addListener(SurviePotes::verifierInfobulleQuetes);
            if (ModList.get().isLoaded("apotheosis")) {
                // palier imposé par le serveur : pas d'écran de choix du palier (Ctrl+T) ni de tutoriel ; aucune touche modifiée (1.7.2)
                NeoForge.EVENT_BUS.addListener(fr.survie.potes.client.PaliersClient::ouverture);
            }
            if (ModList.get().isLoaded("ancient_remnants")) NeoForge.EVENT_BUS.addListener(fr.survie.potes.client.BenedictionsClient::infobulle);
        }
        NeoForge.EVENT_BUS.addListener(SurviePotes::commandes);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, MaisonsVillages::injecter);
        NeoForge.EVENT_BUS.addListener(Recensement::tick);
        NeoForge.EVENT_BUS.addListener(fr.survie.potes.echanges.Echanges::tick);
        NeoForge.EVENT_BUS.addListener(SurviePotes::verifierPlafond);
        NeoForge.EVENT_BUS.addListener(fr.survie.potes.invocations.InvocationsLoyales::arrivee);
        if (ModList.get().isLoaded("curios")) NeoForge.EVENT_BUS.addListener(fr.survie.potes.bagues.BaguesUniques::peutEquiper);
        bus.addListener(QuiAValide::enregistrer);
        fr.survie.potes.briquet.ObjetsBriquet.brancher(bus);
        fr.survie.potes.runes.Runes.brancher(bus);
        fr.survie.potes.supports.SupportsArmure.brancher();
        fr.survie.potes.zenalite.ButinZenalite.brancher(bus);
        NeoForge.EVENT_BUS.addListener(fr.survie.potes.briquet.VerrouPortail::portail);
        NeoForge.EVENT_BUS.addListener(fr.survie.potes.zenalite.PiochesZenalite::recolte);
        NeoForge.EVENT_BUS.addListener(fr.survie.potes.zenalite.PiochesZenalite::vitesse);
        NeoForge.EVENT_BUS.addListener(fr.survie.potes.zenalite.PiochesZenalite::objets);
        NeoForge.EVENT_BUS.addListener(fr.survie.potes.zenalite.PiochesZenalite::explosion);
        if (ModList.get().isLoaded("ftbquests")) fr.survie.potes.quetes.ftb.QuetesFtb.brancher();
        else LOG.info("Survie entre potes : « qui a validé » inactif (FTB Quests absent)");
        if (ModList.get().isLoaded("irons_spellbooks")) fr.survie.potes.magie.MagieIrons.brancher(bus);
        else LOG.info("Survie entre potes : sort « destrier squelette » inactif (Iron's Spells absent)");
        if (ModList.get().isLoaded("apotheosis")) fr.survie.potes.paliers.PaliersApotheosis.brancher();
        else LOG.info("Survie entre potes : palier du monde selon la dimension inactif (Apotheosis absent)");
        if (ModList.get().isLoaded("ancient_remnants")) {
            fr.survie.potes.benedictions.Benedictions.brancher();
            NeoForge.EVENT_BUS.addListener(SurviePotes::verifierRemnants);
        } else LOG.info("Survie entre potes : bénédictions de combat inactives (Ancient Remnants absent)");
        fr.survie.potes.annonces.Annonces.brancher();
        NeoForge.EVENT_BUS.addListener(fr.survie.potes.cartes.CarteNidAmethyste::echanges);
        if (ModList.get().isLoaded("lootr")) verifierBranchement();
        else LOG.info("Survie entre potes : butin partagé inactif (Lootr absent)");
    }

    /**
     * Vérifie au démarrage que notre mixin est bien entré dans Lootr (méthode « survie_potes$butinPartage »
     * présente dans LootrSavedData). Si une mise à jour de Lootr change la méthode visée, le mixin est ignoré
     * (pas de plantage, Lootr normal) et on l'écrit ici en ERREUR dans le log.
     */
    private static void verifierBranchement() {
        try {
            Class<?> c = Class.forName("noobanidus.mods.lootr.common.data.LootrSavedData", false, SurviePotes.class.getClassLoader());
            for (var m : c.getDeclaredMethods()) {
                if (m.getName().contains("survie_potes$butinPartage")) {
                    LOG.info("Survie entre potes : butin partagé branché sur Lootr ({})", m.getName());
                    return;
                }
            }
            LOG.error("Survie entre potes : mixin NON appliqué à Lootr (version de Lootr changée ?) : butin partagé INACTIF");
        } catch (Throwable e) {
            LOG.error("Survie entre potes : impossible de vérifier le branchement sur Lootr : butin partagé peut-être inactif", e);
        }
    }

    /** Vérifie que le mixin « au plus N par village » est entré dans l'assembleur de villages (comme pour Lootr). */
    private static void verifierPlafond(ServerStartedEvent e) {
        try {
            Class<?> c = Class.forName("net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement$Placer", false, SurviePotes.class.getClassLoader());
            for (var m : c.getDeclaredMethods()) {
                if (m.getName().contains("survie_potes$plafondParVillage")) {
                    LOG.info("Survie entre potes : plafond de maisons par village branché ({})", m.getName());
                    return;
                }
            }
            LOG.error("Survie entre potes : mixin NON appliqué à JigsawPlacement$Placer : pas de plafond par village");
        } catch (Throwable t) {
            LOG.error("Survie entre potes : impossible de vérifier le plafond de maisons par village", t);
        }
    }

    /** Vérifie que les calculs de combat d'Ancient Remnants sont bien neutralisés (pas de double bonus avec les nôtres). */
    private static void verifierRemnants(ServerStartedEvent e) {
        try {
            Class<?> c = Class.forName("dev.obscuria.ancient_remnants.common.effect.BlessingEffect$Companion", false, SurviePotes.class.getClassLoader());
            int n = 0;
            for (var m : c.getDeclaredMethods()) if (m.getName().startsWith("handler$") && m.getName().contains("survie_potes$")) n++;
            if (n == 2) LOG.info("Survie entre potes : calculs de combat d'Ancient Remnants neutralisés (2 crochets), nos bénédictions seules comptent");
            else LOG.error("Survie entre potes : mixin NON appliqué à Ancient Remnants ({} crochet(s) sur 2) : vérifier qu'il n'y a pas de double bonus", n);
        } catch (Throwable t) {
            LOG.error("Survie entre potes : impossible de vérifier la neutralisation d'Ancient Remnants", t);
        }
    }

    /** CLIENT : vérifie que l'infobulle « Validée par » est entrée dans le livre de quêtes (comme pour Lootr). */
    private static void verifierInfobulleQuetes(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent e) {
        try {
            Class<?> c = Class.forName("dev.ftb.mods.ftbquests.client.gui.quests.QuestButton", false, SurviePotes.class.getClassLoader());
            for (var m : c.getDeclaredMethods()) {
                if (m.getName().contains("survie_potes$quiAValide")) {
                    LOG.info("Survie entre potes : infobulle « Validée par » branchée sur le livre de quêtes ({})", m.getName());
                    return;
                }
            }
            LOG.error("Survie entre potes : mixin NON appliqué à FTB Quests (version changée ?) : pas de « Validée par » dans l'infobulle");
        } catch (Throwable t) {
            LOG.error("Survie entre potes : impossible de vérifier l'infobulle « Validée par »", t);
        }
    }

    private static void commandes(RegisterCommandsEvent e) {
        LiteralArgumentBuilder<CommandSourceStack> butin = Commands.literal("butin")
                .then(Commands.literal("cibles").executes(c -> cibles(c.getSource())));
        if (ModList.get().isLoaded("lootr")) butin.then(fr.survie.potes.butin.lootr.LootrEssai.commande());
        LiteralArgumentBuilder<CommandSourceStack> racine = Commands.literal(MODID).requires(s -> s.hasPermission(2))
                .then(butin).then(Recensement.commande()).then(fr.survie.potes.briquet.VerrouPortail.commande())
                .then(fr.survie.potes.zenalite.PiochesZenalite.commande())
                .then(fr.survie.potes.echanges.Echanges.commande())
                .then(fr.survie.potes.annonces.Annonces.commande())
                .then(fr.survie.potes.recompenses.Recompenses.commande())
                .then(fr.survie.potes.cartes.CarteNidAmethyste.commande());
        if (ModList.get().isLoaded("ftbquests")) racine.then(fr.survie.potes.quetes.ftb.QuetesFtb.commande());
        if (ModList.get().isLoaded("apotheosis")) racine.then(fr.survie.potes.paliers.PaliersApotheosis.commande());
        e.getDispatcher().register(racine);
    }

    /** Écrit dans le log la liste réelle des objets attrapés par objets_cibles (moins objets_exclus). */
    private static int cibles(CommandSourceStack src) {
        StringBuilder sb = new StringBuilder();
        int n = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            if (ButinPartage.estCibleParListe(item)) {
                sb.append('\n').append(BuiltInRegistries.ITEM.getKey(item));
                n++;
            }
        }
        LOG.info("[butin cibles] {} objets ciblés par la liste (+ objets à affixes Apotheosis : {}) :{}",
                n, Reglages.AFFIXES_APOTHEOSIS.get(), sb);
        int total = n;
        src.sendSuccess(() -> Component.literal(total + " objets ciblés (liste complète dans le log du serveur)"), false);
        return n;
    }
}
