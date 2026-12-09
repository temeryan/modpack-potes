package fr.survie.potes.villages;

import com.mojang.datafixers.util.Pair;
import fr.survie.potes.Reglages;
import fr.survie.potes.SurviePotes;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.levelgen.structure.pools.EmptyPoolElement;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

/**
 * Maisons « d'autres mods » dans les villages (cadrage §9, 2026-12-09).
 * Iron's Spellbooks (prêtre), Sawmill (charpentier) et More Villagers n'ajoutent leurs maisons qu'aux villages VANILLA ;
 * Towns and Towers (namespace kaisyn) a ses propres pools → on y ajoute nos maisons au démarrage du serveur
 * (même technique qu'Iron's : on complète templates / rawTemplates des pools « houses »), avec la variante la plus proche du style.
 * Dans les villages vanilla, on COMPLÈTE seulement le prêtre et le charpentier pour atteindre la part voulue
 * (More Villagers y reste tel quel). Le plafond « au plus N par village » est appliqué par le mixin (Plafonds).
 */
public final class MaisonsVillages {
    private MaisonsVillages() {}

    /** Style choisi pour chaque mod dans une pool : prêtre (Iron's), charpentier (Sawmill), More Villagers. */
    record Styles(String pretre, String charpentier, String moreVillagers, boolean towns) {}

    /**
     * Correspondance pool → variantes. Iron's et Sawmill ont, en plus de plains/taiga/snowy/savanna/desert, des variantes
     * « villages/&lt;thème&gt; » (faites pour Repurposed Structures, blocs vanilla seulement) : badlands, bamboo, birch, cherry,
     * dark_forest, giant_taiga, jungle, mountains, mushroom, oak, swamp → bien plus proches de certains styles T&T.
     * More Villagers n'a que plains/taiga/snowy/savanna/desert.
     */
    static final Map<String, Styles> POOLS = new LinkedHashMap<>();
    static {
        // Villages vanilla : on complète prêtre + charpentier seulement (More Villagers déjà présent, inchangé).
        POOLS.put("minecraft:village/plains/houses", new Styles("plains", "plains", null, false));
        POOLS.put("minecraft:village/taiga/houses", new Styles("taiga", "taiga", null, false));
        POOLS.put("minecraft:village/snowy/houses", new Styles("taiga", "snowy", null, false));
        POOLS.put("minecraft:village/desert/houses", new Styles("badlands", "desert", null, false));
        POOLS.put("minecraft:village/savanna/houses", new Styles("badlands", "savanna", null, false));
        // Towns and Towers (villages générés dans ce pack : biomes vanilla)
        POOLS.put("kaisyn:village/badlands_pueblo/houses", new Styles("badlands", "badlands", "desert", true));
        POOLS.put("kaisyn:village/wooded_badlands_tipi/houses", new Styles("badlands", "badlands", "desert", true));
        POOLS.put("kaisyn:village/birch_forest_romanian/houses", new Styles("birch", "birch", "plains", true));
        POOLS.put("kaisyn:village/flower_forest_japanese/houses", new Styles("cherry", "cherry", "plains", true));
        POOLS.put("kaisyn:village/forest_ruins/houses", new Styles("dark_forest", "dark_forest", "plains", true));
        POOLS.put("kaisyn:village/jungle_tribal/houses", new Styles("jungle", "jungle", "savanna", true));
        POOLS.put("kaisyn:village/sparse_jungle_polynesian/houses", new Styles("bamboo", "bamboo", "savanna", true));
        POOLS.put("kaisyn:village/meadow_swiss/houses", new Styles("mountains", "mountains", "taiga", true));
        POOLS.put("kaisyn:village/mushroom_fields_fantasy/houses", new Styles("mushroom", "mushroom", "plains", true));
        POOLS.put("kaisyn:village/old_growth_taiga_polish/houses", new Styles("giant_taiga", "giant_taiga", "taiga", true));
        POOLS.put("kaisyn:village/snowy_taiga_viking/houses", new Styles("taiga", "snowy", "snowy", true));
        POOLS.put("kaisyn:village/swamp_boat/houses", new Styles("swamp", "swamp", "plains", true));
        // Towns and Towers « exclusifs » : n'apparaissent qu'avec des mods de biomes (Terralith, BOP…) absents du pack ; prêts quand même.
        POOLS.put("kaisyn:village/exclusives/classic/houses", new Styles("oak", "oak", "plains", true));
        POOLS.put("kaisyn:village/exclusives/tudor/houses", new Styles("dark_forest", "dark_forest", "plains", true));
        POOLS.put("kaisyn:village/exclusives/rustic/houses", new Styles("taiga", "taiga", "taiga", true));
        POOLS.put("kaisyn:village/exclusives/swedish/houses", new Styles("taiga", "taiga", "taiga", true));
        POOLS.put("kaisyn:village/exclusives/iberian/houses", new Styles("plains", "desert", "desert", true));
        // Volontairement PAS : exclusives/nilotic (connecteurs « building_floor », pas « building_entrance »),
        // exclusives/mediterranean (maisons en rangées d'angle), exclusives/piglin (Nether), exclusives/wandering_trader_camp
        // (2 tentes), beach_lighthouse/side/* (une seule pièce fixe chacune). Sans pool « houses » : savanna_plateau, grove,
        // snowy_slopes_inn, sunflower_plains_farm, navires.
    }

    /** Poids du prêtre et du charpentier dans les listes (5 % des bâtiments chacun) : ils doivent être présents pour être tirés ;
     *  la fréquence réelle (X % des villages) est réglée par le tirage par village de Plafonds, pas par ce poids. */
    static final double PART_PRETRE_CHARPENTIER = 0.05;

    private static final ResourceKey<StructureProcessorList> VIDE = cle("minecraft:empty");
    private static final ResourceKey<StructureProcessorList> MOUSSE_10 = cle("minecraft:mossify_10_percent");
    private static final ResourceKey<StructureProcessorList> MOUSSE_70 = cle("minecraft:mossify_70_percent");

    private static ResourceKey<StructureProcessorList> cle(String id) {
        return ResourceKey.create(Registries.PROCESSOR_LIST, ResourceLocation.parse(id));
    }

    /** Une variante à ajouter : modèle + processeur + « legacy » (n'écrase pas l'air, comme les villages vanilla) ou non. */
    record Variante(String modele, ResourceKey<StructureProcessorList> processeur, boolean legacy) {}

    /** Mêmes réglages que les mods d'origine (Iron's : legacy + mousse 70 % ; Sawmill : legacy, mousse 10 % en plaine/taïga ; More Villagers : single). */
    static List<Variante> variantes(Famille f, String style) {
        List<Variante> v = new ArrayList<>();
        switch (f) {
            case PRETRE -> {
                if (style.equals("plains")) v.add(new Variante("irons_spellbooks:priest_house", MOUSSE_70, true));
                else if (style.equals("taiga")) v.add(new Variante("irons_spellbooks:priest_house_taiga", MOUSSE_70, true));
                else v.add(new Variante("irons_spellbooks:villages/" + style + "/priest_house", VIDE, true));
            }
            case CHARPENTIER -> {
                switch (style) {
                    case "plains" -> { v.add(new Variante("sawmill:plains_small", MOUSSE_10, true)); v.add(new Variante("sawmill:plains_medium", MOUSSE_10, true)); }
                    case "taiga" -> { v.add(new Variante("sawmill:taiga_small", MOUSSE_10, true)); v.add(new Variante("sawmill:taiga_big", MOUSSE_10, true)); }
                    case "snowy" -> { v.add(new Variante("sawmill:snowy_small", VIDE, true)); v.add(new Variante("sawmill:snowy_medium", VIDE, true)); }
                    case "savanna" -> { v.add(new Variante("sawmill:savanna_small", VIDE, true)); v.add(new Variante("sawmill:savanna_big", VIDE, true)); }
                    case "desert" -> { v.add(new Variante("sawmill:desert_small", VIDE, true)); v.add(new Variante("sawmill:desert_big", VIDE, true)); }
                    default -> { for (String t : List.of("small", "medium", "big")) v.add(new Variante("sawmill:villages/" + style + "/sawmill_" + t, VIDE, true)); }
                }
            }
            case MORE_VILLAGERS -> {
                for (String metier : List.of("woodworker", "oceanographer", "florist", "hunter", "engineer"))
                    v.add(new Variante("morevillagers:village/" + style + "/" + style + "_" + metier, VIDE, false));
            }
        }
        return v;
    }

    /** ServerAboutToStartEvent, priorité LOWEST : après Iron's / Sawmill / More Villagers (leurs ajouts vanilla sont comptés). */
    public static void injecter(ServerAboutToStartEvent e) {
        Plafonds.pctPretre = Reglages.PRETRE_VILLAGES.get();
        Plafonds.pctCharpentier = Reglages.CHARPENTIER_VILLAGES.get();
        Plafonds.maxPretre = Reglages.PRETRE_MAX.get();
        Plafonds.maxCharpentier = Reglages.CHARPENTIER_MAX.get();
        Plafonds.maxMemeMaisonMoreVillagers = Reglages.MV_MAX_MEME.get();
        Plafonds.actif = Reglages.VILLAGES_ACTIVER.get();
        if (!Reglages.VILLAGES_ACTIVER.get()) {
            SurviePotes.LOG.info("Survie entre potes : maisons de villages désactivées (réglage)");
            return;
        }
        try {
            injecterPools(e.getServer());
        } catch (Throwable t) {
            SurviePotes.LOG.error("Survie entre potes : échec de l'ajout des maisons de villages (rien n'est cassé, villages d'origine)", t);
        }
    }

    private static void injecterPools(MinecraftServer server) {
        Registry<StructureTemplatePool> pools = server.registryAccess().registryOrThrow(Registries.TEMPLATE_POOL);
        Registry<StructureProcessorList> processeurs = server.registryAccess().registryOrThrow(Registries.PROCESSOR_LIST);
        var modeles = server.getStructureManager();
        Map<String, Boolean> existe = new LinkedHashMap<>();
        Function<String, Boolean> present = m -> existe.computeIfAbsent(m, k -> modeles.get(ResourceLocation.parse(k)).isPresent());
        List<? extends String> exclues = Reglages.POOLS_EXCLUES.get();
        int nbPools = 0;
        for (var entree : POOLS.entrySet()) {
            String id = entree.getKey();
            if (exclues.contains(id)) continue;
            StructureTemplatePool pool = pools.get(ResourceLocation.parse(id));
            if (pool == null) continue; // mod (Towns and Towers) absent
            Styles s = entree.getValue();
            Map<Famille, Double> parts = new EnumMap<>(Famille.class);
            parts.put(Famille.PRETRE, PART_PRETRE_CHARPENTIER);
            parts.put(Famille.CHARPENTIER, PART_PRETRE_CHARPENTIER);
            if (s.towns()) parts.put(Famille.MORE_VILLAGERS, Reglages.MV_PART_TT.get() / 100.0);
            Map<Famille, String> styles = new EnumMap<>(Famille.class);
            styles.put(Famille.PRETRE, s.pretre());
            styles.put(Famille.CHARPENTIER, s.charpentier());
            if (s.moreVillagers() != null) styles.put(Famille.MORE_VILLAGERS, s.moreVillagers());
            Map<Famille, List<Variante>> aAjouter = new EnumMap<>(Famille.class);
            for (var p : parts.entrySet()) {
                if (p.getValue() <= 0 || !styles.containsKey(p.getKey())) continue;
                List<Variante> vs = new ArrayList<>();
                for (Variante v : variantes(p.getKey(), styles.get(p.getKey()))) if (present.apply(v.modele())) vs.add(v);
                if (!vs.isEmpty()) aAjouter.put(p.getKey(), vs);
            }
            if (aAjouter.isEmpty()) continue;
            String bilan = completer(pool, aAjouter, parts, processeurs);
            if (bilan != null) {
                nbPools++;
                SurviePotes.LOG.info("[villages] {} : {}", id, bilan);
            }
        }
        SurviePotes.LOG.info("Survie entre potes : maisons ajoutées dans {} pools de villages (prêtre dans {} % des villages, charpentier dans {} %, "
                        + "More Villagers {} % des bâtiments T&T ; plafonds par village : prêtre {}, charpentier {}, même maison More Villagers {})",
                nbPools, Plafonds.pctPretre, Plafonds.pctCharpentier, Reglages.MV_PART_TT.get(),
                Plafonds.maxPretre, Plafonds.maxCharpentier, Plafonds.maxMemeMaisonMoreVillagers);
    }

    /**
     * Part visée p_f d'une famille = poids de la famille / poids de tous les BÂTIMENTS de la pool (les éléments « vide » ne comptent pas :
     * certaines pools T&T en ont beaucoup). Poids existants de la famille (ex. prêtre d'Iron's dans plains, poids 4) comptés :
     * on n'ajoute que le complément. Si les poids ajoutés seraient < 1, tous les poids de la pool sont multipliés (×k, ratios gardés).
     */
    private static String completer(StructureTemplatePool pool, Map<Famille, List<Variante>> aAjouter, Map<Famille, Double> parts,
                                     Registry<StructureProcessorList> processeurs) {
        List<Pair<StructurePoolElement, Integer>> brut = pool.rawTemplates;
        Map<Famille, Integer> existant = new EnumMap<>(Famille.class);
        double base = 0;
        for (var p : brut) {
            StructurePoolElement el = p.getFirst();
            if (el == EmptyPoolElement.INSTANCE) continue;
            Famille f = Famille.de(el);
            if (f != null && aAjouter.containsKey(f)) existant.merge(f, p.getSecond(), Integer::sum);
            else base += p.getSecond();
        }
        if (base <= 0) return null;
        double sommeParts = 0;
        for (Famille f : aAjouter.keySet()) sommeParts += parts.get(f);
        sommeParts = Math.min(sommeParts, 0.9);
        Map<Famille, Double> poidsParVariante = new EnumMap<>(Famille.class);
        double minPoids = Double.MAX_VALUE;
        for (var a : aAjouter.entrySet()) {
            double cible = parts.get(a.getKey()) * base / (1 - sommeParts);
            double ajout = cible - existant.getOrDefault(a.getKey(), 0);
            if (ajout <= 0) continue;
            double w = ajout / a.getValue().size();
            poidsParVariante.put(a.getKey(), w);
            minPoids = Math.min(minPoids, w);
        }
        if (poidsParVariante.isEmpty()) return null;
        int k = minPoids >= 1 ? 1 : (int) Math.min(8, Math.ceil(1.0 / minPoids));
        List<Pair<StructurePoolElement, Integer>> nouveau = new ArrayList<>(brut.size() + 8);
        for (var p : brut) nouveau.add(k == 1 ? p : Pair.of(p.getFirst(), p.getSecond() * k));
        StringBuilder bilan = new StringBuilder();
        if (k > 1) bilan.append("poids ×").append(k).append(" ; ");
        for (var a : poidsParVariante.entrySet()) {
            int w = Math.max(1, (int) Math.round(a.getValue() * k));
            for (Variante v : aAjouter.get(a.getKey())) {
                Holder<StructureProcessorList> proc = processeurs.getHolder(v.processeur()).isPresent()
                        ? processeurs.getHolderOrThrow(v.processeur()) : processeurs.getHolderOrThrow(VIDE);
                StructurePoolElement el = (v.legacy() ? SinglePoolElement.legacy(v.modele(), proc) : SinglePoolElement.single(v.modele(), proc))
                        .apply(StructureTemplatePool.Projection.RIGID);
                nouveau.add(Pair.of(el, w));
            }
            bilan.append(a.getKey().name().toLowerCase()).append(" +").append(aAjouter.get(a.getKey()).size()).append("×").append(w)
                 .append(" (").append(aAjouter.get(a.getKey()).get(0).modele()).append(aAjouter.get(a.getKey()).size() > 1 ? "…" : "")
                 .append(") ; ");
        }
        bilan.append("bâtiments d'origine : poids ").append((int) base * k);
        pool.rawTemplates = nouveau;
        pool.templates.clear();
        for (var p : nouveau) for (int i = 0; i < p.getSecond(); i++) pool.templates.add(p.getFirst());
        return bilan.toString();
    }
}
