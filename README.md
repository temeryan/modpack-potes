# Survie entre potes

Modpack **NeoForge 1.21.1** pour une survie entre amis sur un serveur privé : on garde l'esprit de Minecraft,
avec de la **magie** (Iron's Spells 'n Spellbooks, Hazen 'n Stuff), du **butin et des affixes** (Apotheosis),
des **boss** (L_Ender's Cataclysm), des villages plus vivants, des machines (Create) et un livre de quêtes
qui liste les **gros boss** du plus facile au plus dur. On ajoute des mods **petit à petit**, ensemble.

- Minecraft 1.21.1 · NeoForge 21.1.268 · 107 mods + 1 pack de shaders
- Mise à jour **automatique** à chaque lancement (packwiz) : rien à télécharger à la main.
- Règles du serveur : difficulté Difficile, inventaire gardé à la mort, combat entre joueurs désactivé,
  pas de protection des bases (sauf une petite zone au point d'apparition), sauvegardes toutes les 6 h.

## Rejoindre (pour les potes)

1. Installer **[Prism Launcher](https://prismlauncher.org/)** et y ajouter son compte Microsoft (Minecraft acheté).
2. Récupérer le fichier **`Survie entre potes.zip`** (donné par le créateur du serveur) → dans Prism :
   **Ajouter une instance → Importer** → choisir le zip.
3. Lancer l'instance : une fenêtre télécharge les mods (la première fois, quelques minutes), puis le jeu démarre en français.
4. **Multijoueur → Ajouter un serveur** : l'adresse est donnée par le créateur.

Mémoire : 6 Go réservés par défaut (Prism → Modifier l'instance → Paramètres → Mémoire). PC modeste :
touche **K** pour couper les shaders, et réduire la distance de Distant Horizons dans ses options.
Ça rame en forêt : **Options → Packs de ressources** → retirer **Better Leaves** (feuillages touffus) ;
et/ou **Mods → Falling Leaves Plus → Config** → mettre la chance d'apparition des feuilles à 0.

## Crédits

- **Shaders : [Complementary Shaders – Reimagined](https://modrinth.com/shader/complementary-reimagined) par EminGT**
  ([complementary.dev](https://www.complementary.dev/)) — activé par défaut dans ce pack (touche K pour le couper),
  **non modifié**, téléchargé depuis Modrinth au lancement. Merci à EminGT !
- Tous les mods appartiennent à leurs auteurs ; ce dépôt ne contient **aucun jar** de leurs mods :
  seulement la liste (packwiz) qui les télécharge depuis Modrinth et CurseForge, plus nos réglages.
  Seule exception : **notre propre mod** « Survie entre potes » (`mods-maison/`, licence MIT, sources dans `source-mod-survie-potes/`).
- Traduction française de L_Ender's Cataclysm : **notre propre traduction** (pack de ressources
  `survie_potes_traductions`), parce que le fichier français du mod 3.33 est illisible par le jeu.
- Ce même pack complète le français des autres mods (clés absentes) et corrige les traductions fausses ;
  rien pour Supplementaries, Moonlight et Friends&Foes (leurs licences ne permettent pas de publier une adaptation).
- Spice of Life: Onion est un fork de Spice of Life (Sweet Potato / Potato / Carrot Edition) ; Farmer's Delight
  par vectorwing et ses addons par leurs auteurs respectifs (voir les liens).
- Outil : [packwiz](https://packwiz.infra.link/) et packwiz-installer.

## Liste des mods

| Groupe | Mod | Où | Rôle |
|---|---|---|---|
| Cœur | [Apotheosis](https://modrinth.com/mod/apotheosis) (Modrinth) | joueurs + serveur | Le butin : objets rares à affixes (bonus aléatoires), gemmes à sertir, monstres « élites » et envahisseurs, enchantements poussés. |
| Cœur | [Hazen 'n Stuff](https://modrinth.com/mod/hazen-n-stuff) (Modrinth) | joueurs + serveur | Extension d'Iron's : nouveaux sorts, armures et armes de mage, ennemis (Porte-flamme et ses lieutenants, l'Inferno). |
| Cœur | [Iron's Spells 'n Spellbooks](https://modrinth.com/mod/irons-spells-n-spellbooks) (Modrinth) | joueurs + serveur | La magie : livres de sorts, parchemins, table d'inscription, barre de mana, mages ennemis et le Roi mort. |
| Cœur | [L_Ender's Cataclysm](https://modrinth.com/mod/l_enders-cataclysm) (Modrinth) | joueurs + serveur | Les gros donjons et les boss spectaculaires : Ignis, le Léviathan, la Monstruosité de netherite, Scylla, le Gardien de l'Ender… |
| Addons | [Apotheosis x Iron's Spellbooks Compat](https://www.curseforge.com/minecraft/mc-mods/apotheosis-x-irons-spellbooks-compat) (CurseForge) | joueurs + serveur | Affixes de sorts Apotheosis sur bâtons et grimoires d'Iron's. |
| Addons | [Apothic Attributes](https://modrinth.com/mod/apothic-attributes) (Modrinth) | joueurs + serveur | Le panneau des statistiques du joueur (touche) et les attributs : coups critiques, vol de vie, pénétration d'armure… |
| Addons | [Apothic Category Compat](https://modrinth.com/mod/apothic-category-compat) (Modrinth) | serveur | Rien de visible directement : les armes et armures de Cataclysm (et d'autres) reçoivent les bonus aléatoires d'Apotheosis. |
| Addons | [Apothic-Enchanting](https://modrinth.com/mod/apothic-enchanting) (Modrinth) | joueurs + serveur | La table d'enchantement améliorée : bibliothèques spéciales, niveaux au-delà du maximum, nouveaux enchantements. |
| Addons | [Apothic-Spawners](https://modrinth.com/mod/apothic-spawners) (Modrinth) | joueurs + serveur | Les cages à monstres qu'on peut miner et améliorer. |
| Addons | [Cataclysm: Spellbooks](https://modrinth.com/mod/cataclysm-spellbooks) (Modrinth) | joueurs + serveur | Sorts, bâtons et armures de mage aux couleurs des boss de Cataclysm (+ 2 boss). |
| Addons | [Gateways to Eternity](https://modrinth.com/mod/gateways-to-eternity) (Modrinth) | joueurs + serveur | Des portails qu'on ouvre pour affronter des vagues de monstres, avec récompenses à la fin. |
| Addons | [Ice And Fire Smithing](https://modrinth.com/mod/iceandfire_smithing) (Modrinth) | joueurs + serveur | L'acier draconique devient une amélioration à la table de forgeron, comme la netherite (données seulement). |
| Addons | [Iron's Apothic Invaders](https://modrinth.com/mod/irons-apothic-invaders) (Modrinth) | joueurs + serveur | Les mages d'Iron's (Nécromancien, Pyromancien, Archévocateur…) peuvent apparaître comme « envahisseurs » d'Apotheosis. |
| Ajouts | [Amendments](https://modrinth.com/mod/amendments) (Modrinth) | joueurs + serveur | Exigé par Integrated Bosses of Mass Destruction : retouches de blocs vanilla (lanternes murales, chaudrons, panneaux suspendus…). |
| Ajouts | [Ancient Remnants: Monoliths](https://modrinth.com/mod/ancient-remnants) (Modrinth) | joueurs + serveur | Monolithes et monuments anciens (badlands, sommets enneigés, océans froids, cerisiers, forêts, taïgas) : leur Cœur ancestral donne une bénédiction permanente, une seule à la fois ; Codex du monolithe et fragments de recherche (aussi dans les coffres d'avant-postes de pillards). Plus faciles à trouver dans notre pack ; les 3 bénédictions de combat sont faites par notre mod (le mod d'origine ne les applique pas). |
| Ajouts | [Aquamirae](https://modrinth.com/mod/aquamirae) (Modrinth) | joueurs + serveur | Biome glacé du Labyrinthe de glace : pirates, Mère du labyrinthe, Capitaine Cornelia, Briseur de navires. |
| Ajouts | [Bosses of Mass Destruction Forge](https://modrinth.com/mod/bosses-of-mass-destruction-forge) (Modrinth) | joueurs + serveur | 4 boss dans leurs propres structures : Liche de la nuit (tour sur les rivières gelées), Gantelet du Nether (deltas de basalte), Fleur du vide (grottes de la Surface), Obsidilith (îles de l'End). Réglages d'origine gardés : tant qu'une Liche vit et que sa tour est chargée, il fait nuit sur la Surface. |
| Ajouts | [Create](https://modrinth.com/mod/create) (Modrinth) | joueurs + serveur | Machines et mécanismes (Flywheel et Ponder sont inclus dans le jar de Create). |
| Ajouts | [IceAndFire Community Edition](https://www.curseforge.com/minecraft/mc-mods/iceandfire-ce) (CurseForge) | joueurs + serveur | Dragons (feu, glace, foudre) à apprivoiser et à monter, et le bestiaire légendaire : cyclopes, gorgone, hydre, sirènes, serpents de mer, trolls… Les dragons ne détruisent pas les constructions. |
| Ajouts | [Integrated Bosses of Mass Destruction](https://modrinth.com/mod/integrated-bosses-of-mass-destruction) (Modrinth) | serveur | Structures des boss de Bosses of Mass Destruction refaites et bien plus grandes, dans le style d'Integrated Stronghold (données, serveur seulement). |
| Ajouts | [Integrated Stronghold](https://modrinth.com/mod/integrated-stronghold) (Modrinth) | joueurs + serveur | Forteresse de l'End (stronghold) refaite et bien plus grande. |
| Ajouts | [Lootr](https://modrinth.com/mod/lootr) (Modrinth) | joueurs + serveur | Butin personnel : chaque joueur trouve son propre butin dans les coffres, tonneaux, wagonnets et boîtes de Shulker des structures (plus de course au premier arrivé). |
| Ajouts | [Quark](https://modrinth.com/mod/quark) (Modrinth) | joueurs + serveur | Exigé par Integrated Stronghold. RÉDUIT au minimum : on garde surtout ses blocs. |
| Ajouts | [Supplementaries](https://modrinth.com/mod/supplementaries) (Modrinth) | joueurs + serveur | Exigé par Integrated Stronghold : objets et blocs décoratifs. |
| Ajouts | [Survie entre potes](https://github.com/temeryan/modpack-potes/tree/main/source-mod-survie-potes) (ce dépôt) | joueurs + serveur | NOTRE petit mod (MIT, sources dans source-mod-survie-potes/) : butin partagé — sur un même coffre Lootr, minerais, lingots, gemmes, essence arcanique et objets à affixes sont réduits pour les joueurs suivants (100 / 75 / 50 / 30 %) ; maisons du prêtre et du charpentier aussi dans les villages Towns and Towers ; invocations de Cataclysm Spellbooks qui n'attaquent plus les autres joueurs ; dans le livre de quêtes, l'infobulle d'une quête dit qui l'a déjà validée (la progression reste personnelle) ; les quêtes de boss déjà tués (même avant la quête) se valident à la connexion ; nouveau sort de Sang pour Iron's Spells « Invocation : destrier squelette » (monture morte-vivante, plus rapide que le cheval spectral, coûte 1 cœur à l'invocation) ; nouveau sort de Glace « Invocation : Aptrgangr » (un Aptrgangr allié pendant 10 min ; vie et attaque de 60 % à 100 % d'un Aptrgangr sauvage du niveau 1 au niveau 5, multipliées par la puissance des sorts et la puissance de glace) ; palier du monde d'Apotheosis selon la dimension (Nether = Ascension, End = Apogée, ailleurs Havre), sans écran de choix (Ctrl+T ne fait rien) ; Briquet infernal : le Nether est verrouillé, seul ce briquet (3 fragments lâchés par le Crabe d'améthyste, le Kobolédiateur et l'Aptrgangr de Cataclysm + briquet d'amadou, 1000 utilisations) ouvre un portail ; pages d'information dans JEI (où miner chaque minerai, quel boss lâche quel objet, et pour presque tous les objets où les obtenir : coffres de structures, objets posés, échanges, créatures) ; zénalite : générée dans l'Overworld (Y −64 à −32, plus dans l'End) et récoltable seulement avec la Forge infernale de Cataclysm et ses dérivés (Forge du Néant, Brontès, Forge des enfers ; ni autre pioche, ni machine), résiste aux explosions ; Ancient Remnants : bénédictions Chasseur (tirs jusqu'à +50 % selon la distance), Guerrier (corps à corps jusqu'à +50 % selon les monstres autour) et Sentinelle (jusqu'à −20 % de dégâts subis quand la vie est basse) refaites, infobulle de chaque bénédiction dans l'inventaire, fragments de recherche dans les coffres d'avant-postes de pillards ; annonces dans le tchat : chaque boss du livre de quêtes vaincu (« une première sur le serveur ! » la 1re fois) et les premières fois du serveur (Nether, End, Briquet infernal, chaque bénédiction) ; récompenses des quêtes de boss selon le palier (expérience, essence arcanique, émeraudes ; parchemin d'Iron's et gemme d'Apotheosis au hasard aux paliers 3 à 5) ; le cartographe Compagnon vend une « Carte du nid d'améthyste ». |
| Cuisine | [Brewin' And Chewin'](https://modrinth.com/mod/brewin-and-chewin) (Modrinth) | joueurs + serveur | Boissons fermentées et fromages : le fût, les chopes, l'affinage. |
| Cuisine | [Create: Central Kitchen](https://modrinth.com/mod/create-central-kitchen) (Modrinth) | joueurs + serveur | Lien Create × Farmer's Delight : marmites, poêles, planches et fûts automatisés par les machines de Create. |
| Cuisine | [Ender's Delight](https://modrinth.com/mod/enders-delight) (Modrinth) | joueurs + serveur | Cuisine de l'End : cultures de l'End, plats au chorus, cuisinière en pierre de l'End. |
| Cuisine | [Farmer's Cutting: Quark](https://modrinth.com/mod/farmers-cutting-quark) (Modrinth) | serveur | Recettes de planche à découper pour les bois de Quark (données seulement). |
| Cuisine | [Farmer's Delight](https://modrinth.com/mod/farmers-delight) (Modrinth) | joueurs + serveur | Cuisine et agriculture : couteaux, planche à découper, marmite, poêle, nouvelles cultures (chou, tomate, oignon, riz) et des dizaines de plats. |
| Cuisine | [Farmer's Spell 'n Spell Book](https://modrinth.com/mod/farmers-spell) (Modrinth) | joueurs + serveur | Lien Iron's Spells × Farmer's Delight : école de magie Gourmandise, marmite arcanique, plats par école de magie. |
| Cuisine | [L_Ender 's Cataclysm Delight](https://modrinth.com/mod/l_enders-cataclysm-delight) (Modrinth) | joueurs + serveur | Lien Cataclysm × Farmer's Delight : nourriture tirée des créatures et boss de Cataclysm, couteaux, plats de boss qui améliorent les statistiques. |
| Cuisine | [My Nether's Delight](https://modrinth.com/mod/my-nethers-delight) (Modrinth) | joueurs + serveur | Cuisine du Nether (remplace « Nether's Delight », qui n'existe pas en 1.21.1) : hoglin, arpenteur, piments, brasero. |
| Cuisine | [Ocean's Delight](https://modrinth.com/mod/oceans-delight) (Modrinth) | joueurs + serveur | Plats de la mer : poulpe, gardien, algues… cuisinés à la façon Farmer's Delight. |
| Cuisine | [Spice of Life Onion](https://modrinth.com/mod/spice-of-life-onion) (Modrinth) | joueurs + serveur | Le livre de nourriture : manger varié donne des cœurs en plus (jusqu'à +6), sans perte à la mort. |
| Nature | [Friends&Foes (Forge/NeoForge)](https://modrinth.com/mod/friends-and-foes-forge) (Modrinth) | joueurs + serveur | Les créatures perdantes des votes de Mojang : golem de cuivre, lumimeuh, crabe, fripouille, cryologiste, Wildfire… |
| Nature | [Naturalist](https://modrinth.com/mod/naturalist) (Modrinth) | joueurs + serveur | Animaux sauvages : ours, cerfs, lions, serpents, papillons, escargots, oiseaux… qui vivent entre eux. |
| Construction | [Macaw's Bridges](https://modrinth.com/mod/macaws-bridges) (Modrinth) | joueurs + serveur | Ponts et escaliers de pont. |
| Construction | [Macaw's Doors](https://modrinth.com/mod/macaws-doors) (Modrinth) | joueurs + serveur | Portes (style vanilla) dans toutes les essences. |
| Construction | [Macaw's Fences and Walls](https://modrinth.com/mod/macaws-fences-and-walls) (Modrinth) | joueurs + serveur | Clôtures, murets, haies et portails. |
| Construction | [Macaw's Furniture](https://modrinth.com/mod/macaws-furniture) (Modrinth) | joueurs + serveur | Meubles : chaises, tables, armoires, cuisines, lits… |
| Construction | [Macaw's Roofs](https://modrinth.com/mod/macaws-roofs) (Modrinth) | joueurs + serveur | Toits en pente de toutes matières. |
| Construction | [Macaw's Trapdoors](https://modrinth.com/mod/macaws-trapdoors) (Modrinth) | joueurs + serveur | Trappes décoratives. |
| Construction | [Macaw's Windows](https://modrinth.com/mod/macaws-windows) (Modrinth) | joueurs + serveur | Fenêtres, volets, rideaux. |
| Construction | [Sawmill](https://modrinth.com/mod/universal-sawmill) (Modrinth) | joueurs + serveur | Scierie : le tailleur de pierre du bois (escaliers, dalles, portes… de toutes les essences, tous mods) ; villageois Charpentier et ses maisons. |
| Quêtes | [Curious Armor Stands](https://modrinth.com/mod/curious-armor-stands) (Modrinth) | joueurs + serveur |  |
| Quêtes | [FTB Library (NeoForge)](https://www.curseforge.com/minecraft/mc-mods/ftb-library-forge) (CurseForge) | joueurs + serveur | Rien de visible. |
| Quêtes | [FTB Quests (NeoForge)](https://www.curseforge.com/minecraft/mc-mods/ftb-quests-forge) (CurseForge) | joueurs + serveur | Le livre de quêtes (touche, ou icône en haut à gauche de l'inventaire) : missions qui se suivent, cochées automatiquement. |
| Quêtes | [FTB Teams (NeoForge)](https://www.curseforge.com/minecraft/mc-mods/ftb-teams-forge) (CurseForge) | joueurs + serveur | Les équipes (/ftbteams) : la progression des quêtes est partagée dans l'équipe. |
| Quêtes | [MmmMmmMmmMmm](https://modrinth.com/mod/mmmmmmmmmmmm) (Modrinth) | joueurs + serveur |  |
| Confort | [AppleSkin](https://modrinth.com/mod/appleskin) (Modrinth) | joueurs + serveur | Montre la faim et la saturation que rend chaque aliment (barre de faim et infobulles). |
| Confort | [Durability Tooltip](https://modrinth.com/mod/durability-tooltip) (Modrinth) | joueurs | Affiche la durabilité (« Durabilité : 1245 / 1561 ») dans l'info-bulle des outils, armes et armures. |
| Confort | [Pick Up Notifier](https://modrinth.com/mod/pick-up-notifier) (Modrinth) | joueurs + serveur | Liste des objets et de l'expérience ramassés, en bas à droite de l'écran. |
| Confort | [Sophisticated Backpacks](https://modrinth.com/mod/sophisticated-backpacks) (Modrinth) | joueurs + serveur | Sacs à dos améliorables (cuir → fer → or → diamant → netherite) avec modules : ramassage auto, tri, aimant… |
| Confort | [Sophisticated Storage](https://modrinth.com/mod/sophisticated-storage) (Modrinth) | joueurs + serveur | Coffres, tonneaux, boîtes de Shulker et réservoirs améliorables (cuivre → fer → or → diamant → netherite) avec les mêmes modules que les sacs à dos ; contrôleur de stockage relié. Sans limites. |
| Confort | [Visual Workbench](https://modrinth.com/mod/visual-workbench) (Modrinth) | joueurs + serveur | Les objets restent dans l'établi quand on le ferme, et sont affichés posés dessus. |
| Confort | [Waystones](https://modrinth.com/mod/waystones) (Modrinth) | joueurs + serveur | Pierres de téléportation trouvées dans les villages ou posées ; on se téléporte de l'une à l'autre. |
| Villages | [More Villagers](https://www.curseforge.com/minecraft/mc-mods/more-villagers) (CurseForge) | joueurs + serveur | 8 nouveaux métiers de villageois avec leurs postes de travail et échanges : Océanographe, Nethérologue, Endérologue, Forestier (menuisier), Ingénieur, Fleuriste, Chasseur, Mineur. |
| Villages | [Towns and Towers](https://modrinth.com/mod/towns-and-towers) (Modrinth) | serveur | Villages plus grands et différents selon le biome (≈20 styles), avant-postes de pillards variés, bateaux. |
| Graphismes | [Complementary Shaders - Reimagined](https://modrinth.com/shader/complementary-reimagined) (Modrinth) | joueurs | Le pack de shaders activé chez tout le monde : look proche de Minecraft, joli, profils de Potato à Ultra. |
| Graphismes | [Cull Leaves](https://modrinth.com/mod/cull-leaves) (Modrinth) | joueurs | Ne dessine pas l'intérieur des feuillages : plus de FPS en forêt (va avec Better Leaves). |
| Graphismes | [Distant Horizons](https://modrinth.com/mod/distanthorizons) (Modrinth) | joueurs + serveur | Voir très loin (montagnes à l'horizon) grâce à des versions simplifiées des chunks lointains (LOD). |
| Graphismes | [Falling Leaves Plus](https://modrinth.com/mod/falling-leaves-plus) (Modrinth) | joueurs | Feuilles qui tombent des arbres (glands, pommes de pin, flocons…). Se coupe dans ses réglages (Mods → Falling Leaves Plus). |
| Graphismes | [Iris Shaders](https://modrinth.com/mod/iris) (Modrinth) | joueurs | Les shaders : lumière, ombres, eau, ciel. Touche K = activer/couper, O = choisir le pack. |
| Graphismes | [Sodium](https://modrinth.com/mod/sodium) (Modrinth) | joueurs | Beaucoup plus d'images par seconde. |
| Indispensables | [Chunky](https://modrinth.com/mod/chunky) (Modrinth) | serveur | Rien de visible : prépare la carte à l'avance. |
| Indispensables | [Entity Culling](https://modrinth.com/mod/entityculling) (Modrinth) | joueurs | Plus d'images par seconde : ce qui est caché derrière un mur n'est pas dessiné. |
| Indispensables | [FerriteCore](https://modrinth.com/mod/ferrite-core) (Modrinth) | joueurs + serveur | Moins de mémoire utilisée. |
| Indispensables | [ImmediatelyFast](https://modrinth.com/mod/immediatelyfast) (Modrinth) | joueurs | Plus d'images par seconde (texte, interface, cartes). |
| Indispensables | [Jade 🔍](https://modrinth.com/mod/jade) (Modrinth) | joueurs + serveur | Une petite bulle en haut de l'écran : nom du bloc ou du mob visé, sa vie, son mod. |
| Indispensables | [Just Enough Items (JEI)](https://modrinth.com/mod/jei) (Modrinth) | joueurs + serveur | La liste des objets et des recettes à droite de l'inventaire. |
| Indispensables | [Lithium](https://modrinth.com/mod/lithium) (Modrinth) | serveur | Rien de visible : le serveur calcule plus vite (IA des mobs, physique). |
| Indispensables | [ModernFix](https://modrinth.com/mod/modernfix) (Modrinth) | joueurs + serveur | Le jeu démarre plus vite et prend moins de mémoire. |
| Indispensables | [Open Parties and Claims](https://modrinth.com/mod/open-parties-and-claims) (Modrinth) | serveur | Une petite zone protégée au spawn (et, plus tard si on veut, la protection des bases). |
| Indispensables | [Simple Backups](https://modrinth.com/mod/simple-backups) (Modrinth) | serveur | Rien de visible : copie du monde toutes les 6 h, gardée 2 jours. |
| Indispensables | [spark](https://modrinth.com/mod/spark) (Modrinth) | serveur | Rien de visible : outil de mesure du lag (/spark). |
| Indispensables | [Xaero's Minimap](https://modrinth.com/mod/xaeros-minimap) (Modrinth) | joueurs | Mini-carte en coin d'écran + repères (waypoints). |
| Indispensables | [Xaero's World Map](https://modrinth.com/mod/xaeros-world-map) (Modrinth) | joueurs | Carte plein écran (touche M) qui se dessine en explorant. |
| Bibliothèques | [Ace's Spell Utils](https://modrinth.com/mod/aces-spell-utils) (Modrinth) | joueurs + serveur | Rien de visible (outils de sorts partagés). |
| Bibliothèques | [Architectury API](https://modrinth.com/mod/architectury-api) (Modrinth) | joueurs + serveur | Rien de visible. |
| Bibliothèques | [AzureLib](https://modrinth.com/mod/azurelib) (Modrinth) | joueurs + serveur | Rien de visible (animations, comme GeckoLib). |
| Bibliothèques | [Balm](https://modrinth.com/mod/balm) (Modrinth) | joueurs + serveur | Rien de visible. |
| Bibliothèques | [Caelus API](https://modrinth.com/mod/caelus) (Modrinth) | joueurs + serveur | Rien de visible (gère le vol avec des ailes/élytres de mods). |
| Bibliothèques | [CERBON's API](https://modrinth.com/mod/cerbons-api) (Modrinth) | joueurs + serveur | Bibliothèque de Bosses of Mass Destruction. |
| Bibliothèques | [Cloth Config API](https://modrinth.com/mod/cloth-config) (Modrinth) | joueurs + serveur | Les écrans de réglages de certains mods. |
| Bibliothèques | [Create: Dragons Plus](https://modrinth.com/mod/create-dragons-plus) (Modrinth) | joueurs + serveur | Bibliothèque de Create: Central Kitchen (quelques ajouts à Create : teintures liquides, refroidissement en masse). |
| Bibliothèques | [CreativeCore](https://modrinth.com/mod/creativecore) (Modrinth) | joueurs + serveur | Bibliothèque de Spice of Life: Onion. |
| Bibliothèques | [Cristel Lib](https://modrinth.com/mod/cristel-lib) (Modrinth) | serveur | Rien de visible (réglages des structures). |
| Bibliothèques | [Curios API](https://modrinth.com/mod/curios) (Modrinth) | joueurs + serveur | Les emplacements d'accessoires (anneaux, amulettes, livre de sorts). |
| Bibliothèques | [Fragmentum](https://modrinth.com/mod/fragmentum) (Modrinth) | joueurs + serveur | Bibliothèque d'Aquamirae et d'Ancient Remnants. |
| Bibliothèques | [Geckolib](https://modrinth.com/mod/geckolib) (Modrinth) | joueurs + serveur | Rien de visible : fait bouger les modèles animés (mobs, armures, sorts). |
| Bibliothèques | [HazentouveLib](https://modrinth.com/mod/hazentouvelib) (Modrinth) | joueurs + serveur | Rien de visible. |
| Bibliothèques | [Integrated API](https://modrinth.com/mod/integrated-api) (Modrinth) | joueurs + serveur | Bibliothèque d'Integrated Stronghold. |
| Bibliothèques | [Iron's Lib](https://modrinth.com/mod/irons-lib) (Modrinth) | joueurs + serveur | Rien de visible. |
| Bibliothèques | [Jupiter](https://www.curseforge.com/minecraft/mc-mods/jupiter) (CurseForge) | joueurs + serveur | Bibliothèque d'Ice and Fire (configuration). |
| Bibliothèques | [Lionfish-API](https://modrinth.com/mod/lionfish-api) (Modrinth) | joueurs + serveur | Rien de visible. |
| Bibliothèques | [MezzConfig](https://modrinth.com/mod/mezzconfig) (Modrinth) | joueurs + serveur | Rien de visible. |
| Bibliothèques | [MidnightLib](https://modrinth.com/mod/midnightlib) (Modrinth) | joueurs | Bibliothèque de Cull Leaves. |
| Bibliothèques | [Moonlight Lib](https://modrinth.com/mod/moonlight) (Modrinth) | joueurs + serveur | Bibliothèque de Supplementaries (charge aussi nos règles de serveur). |
| Bibliothèques | [Patchouli](https://modrinth.com/mod/patchouli) (Modrinth) | joueurs + serveur | Les livres-guides illustrés en jeu. |
| Bibliothèques | [Placebo](https://modrinth.com/mod/placebo) (Modrinth) | joueurs + serveur | Rien de visible. |
| Bibliothèques | [playerAnimator](https://modrinth.com/mod/playeranimator) (Modrinth) | joueurs + serveur | Rien de visible : anime le joueur pendant les sorts. |
| Bibliothèques | [Puzzles Lib](https://modrinth.com/mod/puzzles-lib) (Modrinth) | joueurs + serveur | Bibliothèque de Pick Up Notifier. |
| Bibliothèques | [Resourceful Lib](https://modrinth.com/mod/resourceful-lib) (Modrinth) | joueurs + serveur | Bibliothèque de Friends&Foes. |
| Bibliothèques | [Sophisticated Core](https://modrinth.com/mod/sophisticated-core) (Modrinth) | joueurs + serveur | Rien de visible. |
| Bibliothèques | [SuperMartijn642's Config Lib](https://modrinth.com/mod/supermartijn642s-config-lib) (Modrinth) | joueurs | Bibliothèque de Durability Tooltip. |
| Bibliothèques | [Uranus](https://www.curseforge.com/minecraft/mc-mods/uranus) (CurseForge) | joueurs + serveur | Bibliothèque d'Ice and Fire. |
| Bibliothèques | [Zeta](https://modrinth.com/mod/zeta) (Modrinth) | joueurs + serveur | Bibliothèque de Quark. |

## Ce que contient ce dépôt

- `pack.toml`, `index.toml`, `mods/`, `shaderpacks/` : la liste packwiz.
- `config/` : nos réglages (Quark réduit, sauvegardes, zones, villages espacés, Distant Horizons, shaders, quêtes (gros boss et leurs récompenses, paliers du monde, bénédictions anciennes), paliers de Spice of Life).
- `moonlight-global-datapacks/survie_potes_regles/` : nos règles (paliers d'Apotheosis : seul Havre débloqué, le palier suit la dimension grâce à notre mod ; table d'enchantement sans plafond de palier ; zénalite dans l'Overworld (Y −64 à −32) et plus dans l'End ; Gateways désactivé, keepInventory) et quelques fichiers de données de mods « Delight » remis au bon format.
- `resourcepacks/survie_potes_traductions/` : notre traduction française (Cataclysm et compléments/corrections des autres mods).
- `mods-maison/` : le jar de notre mod « Survie entre potes » (téléchargé par packwiz comme les autres) ; `source-mod-survie-potes/` : ses sources (MIT).
- `serveur/` : réglages propres au serveur (hors pack joueur), dont `config/survie_potes-common.toml` (pourcentages du butin partagé, « qui a validé » dans le livre de quêtes, palier du monde par dimension, plafonds des bénédictions de combat, annonces, carte du nid d'améthyste).
