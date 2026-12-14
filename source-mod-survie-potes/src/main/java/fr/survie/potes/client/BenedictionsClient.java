package fr.survie.potes.client;

import fr.survie.potes.Reglages;
import fr.survie.potes.benedictions.Courbes;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.GatherEffectScreenTooltipsEvent;

/**
 * CLIENT : en survolant une bénédiction d'Ancient Remnants dans l'inventaire, une infobulle dit ce qu'elle fait VRAIMENT
 * (valeurs de notre mod, plafonnées ; le mod d'origine n'a aucune description). Textes : assets/survie_potes/lang,
 * clés survie_potes.benediction.<effet>.1 / .2 (lignes courtes : l'infobulle ne revient pas à la ligne).
 * Les chiffres viennent du survie_potes-common.toml du joueur (valeurs par défaut = celles du serveur).
 */
public final class BenedictionsClient {
    private BenedictionsClient() {}

    public static void infobulle(GatherEffectScreenTooltipsEvent e) {
        ResourceLocation id = e.getEffectInstance().getEffect().unwrapKey().map(k -> k.location()).orElse(null);
        if (id == null || !"ancient_remnants".equals(id.getNamespace())) return;
        List<Component> t = e.getTooltip();
        String cle = "survie_potes.benediction." + id.getPath();
        switch (id.getPath()) {
            case "hunter_instincts" -> {
                double m = Reglages.CHASSEUR_MAX.get() / 100.0;
                t.add(gris(cle + ".1", Courbes.pourcent(m)));
                t.add(gris(cle + ".2", p(Courbes.chasseur(16, m)), p(Courbes.chasseur(32, m)), p(Courbes.chasseur(48, m)), Courbes.pourcent(m)));
            }
            case "warrior_wrath" -> {
                double m = Reglages.GUERRIER_MAX.get() / 100.0;
                t.add(gris(cle + ".1", Courbes.pourcent(m)));
                t.add(gris(cle + ".2", p(Courbes.guerrier(3, m)), p(Courbes.guerrier(6, m)), p(Courbes.guerrier(9, m)), Courbes.pourcent(m)));
            }
            case "sentinel_aegis" -> {
                double m = Reglages.SENTINELLE_MAX.get() / 100.0;
                t.add(gris(cle + ".1"));
                t.add(gris(cle + ".2", p(Courbes.sentinelle(0.5, m)), p(Courbes.sentinelle(0.25, m)), Courbes.pourcent(m)));
            }
            case "desperate_vitality", "architect_reach", "bountiful_harvest" -> {
                t.add(gris(cle + ".1"));
                t.add(gris(cle + ".2"));
            }
            default -> {
                return;
            }
        }
        t.add(Component.translatable("survie_potes.benediction.permanente").withStyle(ChatFormatting.DARK_GRAY));
    }

    private static String p(double f) {
        return String.valueOf(Courbes.pourcent(f));
    }

    private static Component gris(String cle, Object... args) {
        return Component.translatable(cle, args).withStyle(ChatFormatting.GRAY);
    }
}
