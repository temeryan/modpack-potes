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
    public static final ModConfigSpec.BooleanValue VILLAGES_ACTIVER;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> POOLS_EXCLUES;
    public static final ModConfigSpec.IntValue PRETRE_VILLAGES;
    public static final ModConfigSpec.IntValue PRETRE_MAX;
    public static final ModConfigSpec.IntValue CHARPENTIER_VILLAGES;
    public static final ModConfigSpec.IntValue CHARPENTIER_MAX;
    public static final ModConfigSpec.DoubleValue MV_PART_TT;
    public static final ModConfigSpec.IntValue MV_MAX_MEME;
    public static final ModConfigSpec.BooleanValue BAGUES_UNIQUES;
    public static final ModConfigSpec.BooleanValue INVOCATIONS_LOYALES;
    public static final ModConfigSpec.BooleanValue QUETES_QUI_A_VALIDE;
    public static final ModConfigSpec.BooleanValue QUETES_BOSS_DEJA_TUES;
    public static final ModConfigSpec.BooleanValue PALIERS_ACTIVER;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> PALIERS_PAR_DIMENSION;
    public static final ModConfigSpec.ConfigValue<String> PALIERS_DEFAUT;
    public static final ModConfigSpec.BooleanValue PALIERS_MESSAGE;
    public static final ModConfigSpec.BooleanValue VERROU_PORTAIL;
    public static final ModConfigSpec.BooleanValue ZENALITE_PIOCHES;
    public static final ModConfigSpec.BooleanValue ZENALITE_EXPLOSIONS;
    public static final ModConfigSpec.BooleanValue BENEDICTIONS_ACTIVER;
    public static final ModConfigSpec.IntValue CHASSEUR_MAX;
    public static final ModConfigSpec.IntValue GUERRIER_MAX;
    public static final ModConfigSpec.IntValue SENTINELLE_MAX;
    public static final ModConfigSpec.BooleanValue ANNONCES_BOSS;
    public static final ModConfigSpec.BooleanValue ANNONCES_PREMIERES;
    public static final ModConfigSpec.BooleanValue ANNONCES_BENEDICTIONS;
    public static final ModConfigSpec.BooleanValue CARTE_NID;
    public static final ModConfigSpec.IntValue CARTE_NID_PRIX;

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

        b.comment("Maisons d'autres mods dans les villages (lu au démarrage du serveur ; redémarrer après un changement).",
                  "Iron's Spellbooks (maison du prêtre), Sawmill (maison du charpentier) et More Villagers n'ajoutent leurs maisons",
                  "qu'aux villages VANILLA. Ce mod les ajoute aussi aux villages de Towns and Towers (variante la plus proche du style),",
                  "et complète le prêtre et le charpentier dans les villages vanilla. Un mod absent = rien n'est ajouté pour lui.",
                  "Chaque village est tiré au sort une fois (toujours le même résultat pour un même monde) pour le prêtre et le charpentier.")
         .push("maisons_villages");
        VILLAGES_ACTIVER = b.comment("false = ne rien ajouter et aucun plafond (villages tels que les mods les font).")
                            .define("activer", true);
        POOLS_EXCLUES = b.comment("Pools à laisser telles quelles, ex. \"kaisyn:village/wooded_badlands_tipi/houses\" (liste complète dans le log au démarrage).")
                         .defineListAllowEmpty("pools_exclues", List.of(), () -> "kaisyn:village/swamp_boat/houses",
                                               o -> o instanceof String s && s.contains(":"));
        b.comment("Maison du prêtre (Iron's Spellbooks) : villages vanilla ET Towns and Towers.").push("pretre");
        PRETRE_VILLAGES = b.comment("Pourcentage des villages qui ont une maison du prêtre (s'il reste une place assez grande).",
                                    "100 = pas de tirage (fréquence d'origine des mods), 0 = aucune maison du prêtre nulle part.")
                           .defineInRange("villages_pourcent", 85, 0, 100);
        PRETRE_MAX = b.comment("Au plus N maisons du prêtre par village (0 = pas de limite).")
                      .defineInRange("max_par_village", 1, 0, 10);
        b.pop();
        b.comment("Maison du charpentier (Sawmill) : villages vanilla ET Towns and Towers.").push("charpentier");
        CHARPENTIER_VILLAGES = b.comment("Pourcentage des villages qui ont une maison du charpentier (s'il reste une place assez grande).",
                                         "100 = pas de tirage (fréquence d'origine des mods), 0 = aucune maison du charpentier nulle part.")
                                .defineInRange("villages_pourcent", 55, 0, 100);
        CHARPENTIER_MAX = b.comment("Au plus N maisons du charpentier par village (0 = pas de limite).")
                           .defineInRange("max_par_village", 1, 0, 10);
        b.pop();
        b.comment("Maisons More Villagers (5 métiers) : seulement Towns and Towers (dans les villages vanilla, More Villagers reste tel quel).")
         .push("more_villagers");
        MV_PART_TT = b.comment("Part visée (%) dans les villages Towns and Towers, les 5 maisons ensemble. 0 = aucune.")
                      .defineInRange("part_pourcent_towns_and_towers", 12.0, 0.0, 40.0);
        MV_MAX_MEME = b.comment("Au plus N fois la MÊME maison More Villagers par village (0 = pas de limite, comme le mod d'origine).")
                       .defineInRange("max_meme_maison_par_village", 0, 0, 10);
        b.pop();
        b.pop();
        b.comment("Invocations de Cataclysm Spellbooks (Koboleton, Koboldiateur, Draugr, Rôdeur, Guetteur, Vestige…) :",
                  "l'addon n'enlève pas le ciblage d'origine du monstre Cataclysm (« attaquer le joueur le plus proche »),",
                  "donc elles attaquent les AUTRES joueurs. true = on retire ce ciblage : elles n'attaquent plus que ce",
                  "que leur invocateur attaque ou ce qui l'attaque, comme les invocations d'Iron's.").push("invocations");
        INVOCATIONS_LOYALES = b.define("corriger_cataclysm_spellbooks", true);
        b.pop();
        b.comment("Bagues (Curios) : les 4 emplacements de bague acceptent toutes les bagues (pack de données) ;",
                  "true = on ne peut pas porter deux fois la même bague en même temps.").push("bagues");
        BAGUES_UNIQUES = b.define("pas_deux_fois_la_meme", true);
        b.pop();
        b.comment("Livre de quêtes (FTB Quests) : la progression reste PERSONNELLE (chaque joueur sa propre équipe),",
                  "mais en survolant une quête on voit qui l'a déjà validée (« Validée par : … », tous les joueurs du serveur).").push("quetes");
        QUETES_QUI_A_VALIDE = b.comment("false = ne rien afficher (pris en compte en jeu en moins de 5 s).")
                               .define("afficher_qui_a_valide", true);
        QUETES_BOSS_DEJA_TUES = b.comment("Chapitre « Gros boss » : à chaque connexion, valide les quêtes des boss que le joueur a DÉJÀ tués",
                                          "(statistique vanilla « tué », même tués avant la quête ou quand elle était verrouillée).")
                                 .define("valider_boss_deja_tues", true);
        b.pop();
        b.comment("Palier du monde d'Apotheosis selon la DIMENSION où se trouve le joueur (décision du créateur 2026-12-11).",
                  "Le palier est remis automatiquement à l'arrivée, à la connexion, à la réapparition, et vérifié toutes les 2 s",
                  "(un joueur ne peut pas le changer lui-même : l'écran de choix d'Apotheosis est retiré côté joueur).",
                  "Paliers : haven (Havre, 1), frontier (Frontière, 2), ascent (Ascension, 3), summit (Sommet, 4), pinnacle (Apogée, 5).")
         .push("paliers_apotheosis");
        PALIERS_ACTIVER = b.comment("false = ne plus toucher au palier (il reste celui que le joueur a à ce moment-là).")
                           .define("activer", true);
        PALIERS_PAR_DIMENSION = b.comment("\"dimension=palier\", ex. \"minecraft:the_nether=ascent\". Une dimension absente de la liste = palier par défaut.")
                                 .defineListAllowEmpty("par_dimension", List.of("minecraft:the_nether=ascent", "minecraft:the_end=pinnacle"),
                                                       () -> "minecraft:the_nether=ascent",
                                                       o -> o instanceof String s && fr.survie.potes.paliers.Correspondance.entreeValide(s));
        PALIERS_DEFAUT = b.comment("Palier de toutes les autres dimensions (Surface, Aether, Twilight…).")
                          .define("defaut", "haven", o -> o instanceof String s && fr.survie.potes.paliers.Correspondance.PALIERS.contains(s));
        PALIERS_MESSAGE = b.comment("Afficher « Palier du monde : Ascension (3) » au-dessus de la barre d'objets quand le palier change.")
                           .define("message", true);
        b.pop();
        b.comment("Briquet infernal (décision du créateur 2026-12-11) : le Nether est verrouillé. Un portail du Nether ne s'ouvre",
                  "que si le feu est posé par un Briquet infernal (3 fragments de boss Cataclysm + briquet d'amadou, 1000 utilisations).",
                  "Briquet d'amadou, boule de feu, distributeur, propagation du feu, lave, foudre… : le cadre reste éteint.",
                  "Les portails de retour créés à l'arrivée dans une dimension et les portails déjà ouverts ne sont pas touchés.")
         .push("briquet_infernal");
        VERROU_PORTAIL = b.comment("false = portails du Nether comme en vanilla (n'importe quel feu les ouvre).")
                          .define("verrou_portail", true);
        b.pop();
        b.comment("Zénalite (décision du créateur 2026-12-11) : ses minerais (tag de bloc survie_potes:zenalite_ores) ne se récoltent",
                  "qu'avec une pioche du tag d'objet survie_potes:pioches_zenalite (Forge infernale et Forge du Néant de Cataclysm).",
                  "Toute autre pioche (et la main) : rien n'est lâché et le bloc se casse aussi lentement qu'à mains nues avec le mauvais outil.",
                  "Machines (foreuses de Create…) et autres casseurs de blocs : rien n'est lâché non plus (ni expérience).")
         .push("zenalite");
        ZENALITE_PIOCHES = b.comment("false = règles normales des tags (pioche en diamant minimum, voir le pack de données survie_potes_regles).")
                            .define("pioches_autorisees_seulement", true);
        ZENALITE_EXPLOSIONS = b.comment("true = les minerais de zénalite résistent aux explosions (TNT, creepers…) : le bloc reste, comme les débris antiques.")
                               .define("resiste_aux_explosions", true);
        b.pop();
        b.comment("Bénédictions de combat d'Ancient Remnants (décision du créateur 2026-12-14, option B) : le mod d'origine ne les",
                  "applique pas (code mort sous NeoForge 1.21.1) ; notre mod les refait, plafonnées. Lu à chaque coup (pas besoin de redémarrer).",
                  "Chasseur (monolithe des badlands) : TIRS (flèches, carreaux, tridents ; pas les sorts) → bonus de dégâts selon la distance",
                  "  de la cible, courbe d'origine ramenée au plafond : 50 → +2 % à 16 blocs, +7 % à 32, +17 % à 48, +50 % à 64 et plus.",
                  "Guerrier (monolithe des sommets enneigés) : CORPS À CORPS (pas les sorts) → bonus selon le nombre de monstres hostiles",
                  "  à 12 blocs ou moins (sans vos invocations) : 50 → +2 % avec 3, +7 % avec 6, +17 % avec 9, +50 % avec 12 et plus.",
                  "Sentinelle (monolithe des océans froids) : dégâts SUBIS réduits selon la vie restante (après armure et enchantements) :",
                  "  20 → −5 % à 50 % de vie, −12 % à 25 %, −20 % à 10 % ou moins (ligne droite entre ces points, 0 à pleine vie).")
         .push("benedictions");
        BENEDICTIONS_ACTIVER = b.comment("false = aucune des 3 bénédictions de combat ne fait rien (comme le mod d'origine).")
                                .define("activer", true);
        CHASSEUR_MAX = b.comment("Chasseur : bonus maximal (%) des tirs, atteint à 64 blocs (l'original : 100).")
                        .defineInRange("chasseur_max_pourcent", 50, 0, 100);
        GUERRIER_MAX = b.comment("Guerrier : bonus maximal (%) au corps à corps, atteint avec 12 monstres autour (l'original : 100).")
                        .defineInRange("guerrier_max_pourcent", 50, 0, 100);
        SENTINELLE_MAX = b.comment("Sentinelle : réduction maximale (%) des dégâts subis, atteinte à 10 % de vie ou moins.")
                          .defineInRange("sentinelle_max_pourcent", 20, 0, 80);
        b.pop();
        b.comment("Annonces dans le tchat, à tous les joueurs (décision du créateur 2026-12-14).",
                  "Ce qui a déjà été fait est gardé dans le monde (fichier data/survie_potes_annonces.dat). Au 1er démarrage avec",
                  "cette version, tout ce que les joueurs ont DÉJÀ fait (statistiques, progrès, effets) est noté sans annonce.")
         .push("annonces");
        ANNONCES_BOSS = b.comment("« ⚔ <joueur> a vaincu <boss> ! (Palier N) » à chaque boss du chapitre « Gros boss » tué par un joueur",
                                  "(+ « — une première sur le serveur ! » la 1re fois que quelqu'un le tue).")
                         .define("boss", true);
        ANNONCES_PREMIERES = b.comment("« 🏆 Première fois sur le serveur : <joueur> entre dans le Nether ! » (Nether, End, Briquet infernal) :",
                                       "une seule fois par monde.")
                              .define("premieres", true);
        ANNONCES_BENEDICTIONS = b.comment("Avec premieres = true : aussi la 1re personne à obtenir chacune des 6 bénédictions d'Ancient Remnants.")
                                 .define("premieres_benedictions", true);
        b.pop();
        b.comment("Carte du nid d'améthyste (décision du créateur 2026-12-14) : le cartographe Compagnon (niveau 3) peut la vendre",
                  "(émeraudes + 1 boussole) ; elle mène au nid d'améthyste de Cataclysm le plus proche (Crabe d'améthyste).",
                  "Lu au démarrage du serveur ; seuls les villageois qui montent au niveau 3 après coup peuvent la proposer.")
         .push("carte_nid_amethyste");
        CARTE_NID = b.define("activer", true);
        CARTE_NID_PRIX = b.comment("Prix en émeraudes (+ 1 boussole).").defineInRange("prix_emeraudes", 14, 1, 64);
        b.pop();
        SPEC = b.build();
    }

    private Reglages() {}
}
