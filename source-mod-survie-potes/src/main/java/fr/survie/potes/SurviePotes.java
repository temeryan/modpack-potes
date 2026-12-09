package fr.survie.potes;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import fr.survie.potes.butin.ButinPartage;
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
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** « Survie entre potes » : petites règles propres au modpack. Aujourd'hui : butin partagé (Lootr). */
@Mod(SurviePotes.MODID)
public final class SurviePotes {
    public static final String MODID = "survie_potes";
    public static final Logger LOG = LoggerFactory.getLogger("Survie entre potes");

    public SurviePotes(IEventBus bus, ModContainer mod) {
        mod.registerConfig(ModConfig.Type.COMMON, Reglages.SPEC);
        NeoForge.EVENT_BUS.addListener(SurviePotes::commandes);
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

    private static void commandes(RegisterCommandsEvent e) {
        LiteralArgumentBuilder<CommandSourceStack> butin = Commands.literal("butin")
                .then(Commands.literal("cibles").executes(c -> cibles(c.getSource())));
        if (ModList.get().isLoaded("lootr")) butin.then(fr.survie.potes.butin.lootr.LootrEssai.commande());
        e.getDispatcher().register(Commands.literal(MODID).requires(s -> s.hasPermission(2)).then(butin));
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
