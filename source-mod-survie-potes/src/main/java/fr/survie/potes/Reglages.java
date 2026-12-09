package fr.survie.potes;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

/** config/survie_potes-common.toml — seule la copie du SERVEUR compte (tout se calcule côté serveur). */
public final class Reglages {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue ACTIVER;
    public static final ModConfigSpec.ConfigValue<List<? extends Integer>> POURCENTAGES;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> OBJETS_CIBLES;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> OBJETS_EXCLUS;
    public static final ModConfigSpec.BooleanValue AFFIXES_APOTHEOSIS;
    public static final ModConfigSpec.BooleanValue MESSAGE;

    /** Défaut (créateur, 2026-12-09) : essence arcanique + minerais, matériaux bruts, lingots, gemmes, blocs de stockage. */
    /** Défaut (créateur, 2026-12-09) : essence arcanique + minerais, matériaux bruts, lingots, gemmes et leurs blocs.
     *  Pas #c:storage_blocks entier : il contient aussi caisses de légumes, botte de foin, bloc d'os, de slime…
     *  → seulement les sous-tags des matériaux minéraux présents dans le pack (relevé du 2026-12-09). */
    public static final List<String> CIBLES_DEFAUT = List.of("irons_spellbooks:arcane_essence",
            "#c:ores", "#c:raw_materials", "#c:ingots", "#c:gems",
            "#c:storage_blocks/coal", "#c:storage_blocks/copper", "#c:storage_blocks/iron", "#c:storage_blocks/gold",
            "#c:storage_blocks/diamond", "#c:storage_blocks/emerald", "#c:storage_blocks/lapis", "#c:storage_blocks/redstone",
            "#c:storage_blocks/netherite", "#c:storage_blocks/raw_copper", "#c:storage_blocks/raw_iron",
            "#c:storage_blocks/raw_gold", "#c:storage_blocks/silver", "#c:storage_blocks/raw_silver",
            "#c:storage_blocks/zinc", "#c:storage_blocks/raw_zinc", "#c:storage_blocks/brass");
    /** Matériaux de boss attrapés par ces tags (relevé du pack 2026-12-09) : lingots d'acier draconique (sang de dragon),
     *  lingot spectral (fantôme d'Ice and Fire), lingot de pyrium (Pyromus, Aegis, sac de Tyros, chambre forte de la citadelle). */
    public static final List<String> EXCLUS_DEFAUT = List.of("iceandfire:dragonsteel_fire_ingot",
            "iceandfire:dragonsteel_ice_ingot", "iceandfire:dragonsteel_lightning_ingot", "iceandfire:ghost_ingot",
            "irons_spellbooks:pyrium_ingot");

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("Butin partagé (Lootr) : chaque joueur a son propre butin dans un coffre Lootr, mais les objets",
                  "« de puissance » ci-dessous sont réduits pour les joueurs suivants sur un MÊME conteneur",
                  "(coffre, coffre piégé, tonneau, boîte de Shulker, wagonnet). Le reste du butin reste à 100 %.")
         .push("butin_partage");
        ACTIVER = b.comment("Activer la réduction (false = Lootr normal, 100 % pour tout le monde).")
                   .define("activer", true);
        POURCENTAGES = b.comment("Pourcentage reçu selon le rang : 1er joueur, 2e, 3e, 4e… (le dernier vaut pour tous les suivants).",
                                 "Rang = nombre de joueurs distincts ayant déjà ouvert ce conteneur. Valeurs de 0 à 100.")
                        .defineListAllowEmpty("pourcentages_par_rang", List.of(100, 75, 50, 30),
                                              () -> 100, o -> o instanceof Integer i && i >= 0 && i <= 100);
        OBJETS_CIBLES = b.comment("Objets réduits : identifiants (mod:objet) ou tags (#mod:tag). Une pile voit sa quantité",
                                  "multipliée par le pourcentage (arrondi au hasard). Pas les pépites (#c:nuggets absent exprès).",
                                  "Liste réelle des objets attrapés : commande /survie_potes butin cibles (log du serveur).")
                         .defineListAllowEmpty("objets_cibles", CIBLES_DEFAUT,
                                               () -> "irons_spellbooks:arcane_essence", o -> o instanceof String s && !s.isBlank());
        OBJETS_EXCLUS = b.comment("Jamais réduits, même s'ils sont dans un tag ciblé (objets de quête, matériaux de boss…).",
                                  "Identifiants (mod:objet) ou tags (#mod:tag).")
                         .defineListAllowEmpty("objets_exclus", EXCLUS_DEFAUT,
                                               () -> "minecraft:dirt", o -> o instanceof String s && !s.isBlank());
        AFFIXES_APOTHEOSIS = b.comment("Réduire aussi les objets à affixes d'Apotheosis (objet portant une rareté ou des affixes) :",
                                       "chacun est gardé avec une probabilité égale au pourcentage.")
                              .define("objets_a_affixes_apotheosis", true);
        MESSAGE = b.comment("Prévenir le joueur (message gris dans le chat) quand quelque chose a été réduit.")
                   .define("message", true);
        b.pop();
        SPEC = b.build();
    }

    private Reglages() {}
}
