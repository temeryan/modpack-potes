package fr.survie.potes.client;

import fr.survie.potes.SurviePotes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.server.packs.repository.PackRepository;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * CLIENT SEULEMENT. options.txt du pack est « preserve » (jamais écrasé) : les joueurs déjà installés n'ont pas reçu
 * le pack de ressources Better Leaves activé. Une seule fois (réglage feuillages_actives_une_fois dans survie_potes-client.toml) :
 * sur l'écran titre, s'il est disponible et pas activé, on l'active juste SOUS nos traductions (elles restent au-dessus),
 * on enregistre les options et on recharge les ressources. Ensuite plus jamais (un joueur peut le retirer s'il rame).
 */
public final class FeuillagesUneFois {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue FAIT;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        FAIT = b.comment("true = l'activation automatique (une seule fois) du pack de ressources Better Leaves a déjà eu lieu ;",
                         "elle ne se refera jamais. Vous pouvez retirer le pack dans Options > Packs de ressources.")
                .define("feuillages_actives_une_fois", false);
        SPEC = b.build();
    }

    private static boolean essaye = false;

    private FeuillagesUneFois() {}

    public static void tick(ClientTickEvent.Post e) {
        if (essaye) return;
        Minecraft mc = Minecraft.getInstance();
        // seulement quand le chargement est FINI (plus d'écran de chargement, écran titre affiché) : options.txt est alors
        // entièrement relu, touches des mods comprises → l'enregistrement fait par updateResourcePacks ne peut rien écraser (1.7.2)
        if (mc.getOverlay() != null || !(mc.screen instanceof TitleScreen) || mc.options == null) return;
        essaye = true;
        try {
            if (!SPEC.isLoaded() || FAIT.get()) return;
            PackRepository depot = mc.getResourcePackRepository();
            String feuilles = null;
            for (String id : depot.getAvailableIds()) {
                if (id.startsWith("file/Better-Leaves") && (feuilles == null || id.compareTo(feuilles) > 0)) feuilles = id;
            }
            List<String> choisis = new ArrayList<>(depot.getSelectedIds());
            if (feuilles != null && !choisis.contains(feuilles)) {
                int trad = choisis.indexOf("file/survie_potes_traductions");
                if (trad >= 0) choisis.add(trad, feuilles); // juste sous nos traductions (la fin de la liste = au-dessus)
                else choisis.add(feuilles);
                depot.setSelected(choisis);
                mc.options.updateResourcePacks(depot); // enregistre options.txt et recharge les ressources
                SurviePotes.LOG.info("Survie entre potes : pack de ressources {} activé (une seule fois)", feuilles);
            } else {
                SurviePotes.LOG.info("Survie entre potes : Better Leaves {} — rien à faire", feuilles == null ? "absent" : "déjà activé");
            }
            FAIT.set(true);
            SPEC.save();
        } catch (Throwable t) {
            SurviePotes.LOG.error("Survie entre potes : activation de Better Leaves impossible (sans gravité)", t);
        }
    }
}
