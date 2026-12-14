package fr.survie.potes.annonces;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import fr.survie.potes.Reglages;
import fr.survie.potes.SurviePotes;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * Annonces dans le tchat (décision du créateur 2026-12-14), côté SERVEUR :
 * <ul>
 * <li>boss du chapitre FTB « Gros boss » tué par un joueur : « ⚔ Joueur a vaincu Boss ! (Palier N) », + « — une première sur
 *   le serveur ! » si personne ne l'avait encore tué. La liste des boss et leur palier viennent de FTB Quests (tâches « tuer »
 *   du chapitre gros_boss, palier lu dans le sous-titre « Palier N · … ») : {@link #PALIER_BOSS}, rempli par QuetesFtb.</li>
 * <li>« premières fois » du monde : entrer dans le Nether, dans l'End, fabriquer un Briquet infernal, recevoir chacune des
 *   6 bénédictions d'Ancient Remnants : « 🏆 Première fois sur le serveur : Joueur entre dans le Nether ! ».</li>
 * </ul>
 * Mémoire : SavedData du monde (data/survie_potes_annonces.dat) : clés « boss/&lt;entité&gt; », « nether », « end », « briquet »,
 * « benediction/&lt;effet&gt; ». Au 1er démarrage de cette version, tout ce qui est DÉJÀ fait (statistiques « tué » et
 * « fabriqué », progrès Nether/End, effets actifs des joueurs) est noté sans annonce : pas de « première » en retard.
 * Textes traduisibles (clés survie_potes.annonce.* du mod) : chaque joueur les lit dans sa langue, noms de boss compris.
 */
public final class Annonces {
    private Annonces() {}

    /** Entité → palier (1–5) si c'est un « Gros boss », sinon null. Remplacé par QuetesFtb quand FTB Quests est là. */
    public static volatile Function<EntityType<?>, Integer> PALIER_BOSS = t -> null;

    static final String NOM_FICHIER = "survie_potes_annonces";
    public static final List<String> BENEDICTIONS = List.of("hunter_instincts", "warrior_wrath", "sentinel_aegis",
            "desperate_vitality", "architect_reach", "bountiful_harvest");
    private static final ResourceLocation BRIQUET = ResourceLocation.fromNamespaceAndPath(SurviePotes.MODID, "briquet_infernal");

    public static void brancher() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Annonces::mort);
        NeoForge.EVENT_BUS.addListener(Annonces::dimension);
        NeoForge.EVENT_BUS.addListener(Annonces::fabrication);
        NeoForge.EVENT_BUS.addListener(Annonces::effet);
        NeoForge.EVENT_BUS.addListener(Annonces::demarrage);
        SurviePotes.LOG.info("Survie entre potes : annonces (boss vaincus, premières fois) branchées");
    }

    // ------------------------------------------------------------------ mémoire du monde
    public static final class Donnees extends SavedData {
        final Set<String> faits = new TreeSet<>();
        boolean initialise = false;

        static Donnees lire(CompoundTag t, HolderLookup.Provider p) {
            Donnees d = new Donnees();
            d.initialise = t.getBoolean("initialise");
            ListTag l = t.getList("faits", Tag.TAG_STRING);
            for (int i = 0; i < l.size(); i++) d.faits.add(l.getString(i));
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag t, HolderLookup.Provider p) {
            t.putBoolean("initialise", initialise);
            ListTag l = new ListTag();
            for (String f : faits) l.add(StringTag.valueOf(f));
            t.put("faits", l);
            return t;
        }

        /** true si c'est nouveau (et le note). */
        boolean noter(String cle) {
            if (!faits.add(cle)) return false;
            setDirty();
            return true;
        }
    }

    static Donnees donnees(MinecraftServer s) {
        return s.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Donnees::new, Donnees::lire, null), NOM_FICHIER);
    }

    // ------------------------------------------------------------------ événements
    private static void mort(LivingDeathEvent e) {
        if (e.isCanceled()) return;
        LivingEntity mort = e.getEntity();
        if (!(mort.level() instanceof ServerLevel)) return;
        Integer palier;
        try {
            palier = PALIER_BOSS.apply(mort.getType());
        } catch (Throwable t) {
            SurviePotes.LOG.error("[annonces] liste des boss illisible", t);
            return;
        }
        if (palier == null) return;
        ServerPlayer tueur = tueur(e.getSource().getEntity(), mort);
        if (tueur == null) return;
        bossVaincu(tueur.server, tueur.getDisplayName(), mort.getType(), palier);
    }

    private static ServerPlayer tueur(Entity source, LivingEntity mort) {
        if (source instanceof ServerPlayer p) return p;
        if (source instanceof OwnableEntity o && o.getOwner() instanceof ServerPlayer p) return p;   // loup, invocation…
        return mort.getKillCredit() instanceof ServerPlayer p ? p : null;                          // comme la statistique « tué »
    }

    static void bossVaincu(MinecraftServer s, Component joueur, EntityType<?> type, int palier) {
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
        boolean premiere = donnees(s).noter("boss/" + id);
        SurviePotes.LOG.info("[annonces] {} a vaincu {} (palier {}){}", joueur.getString(), id, palier, premiere ? " — première sur le serveur" : "");
        if (!Reglages.ANNONCES_BOSS.get()) return;
        Component m = Component.translatable(premiere ? "survie_potes.annonce.boss_premiere" : "survie_potes.annonce.boss",
                joueur, type.getDescription(), palier).withStyle(ChatFormatting.GOLD);
        s.getPlayerList().broadcastSystemMessage(m, false);
    }

    private static void dimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        if (e.getTo() == Level.NETHER) premiere(p.server, p.getDisplayName(), "nether", null);
        else if (e.getTo() == Level.END) premiere(p.server, p.getDisplayName(), "end", null);
    }

    private static void fabrication(PlayerEvent.ItemCraftedEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        if (BRIQUET.equals(BuiltInRegistries.ITEM.getKey(e.getCrafting().getItem())))
            premiere(p.server, p.getDisplayName(), "briquet", null);
    }

    private static void effet(MobEffectEvent.Added e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        ResourceLocation id = e.getEffectInstance().getEffect().unwrapKey().map(ResourceKey::location).orElse(null);
        if (id == null || !"ancient_remnants".equals(id.getNamespace()) || !BENEDICTIONS.contains(id.getPath())) return;
        premiere(p.server, p.getDisplayName(), "benediction/" + id.getPath(),
                Component.translatable(e.getEffectInstance().getEffect().value().getDescriptionId()));
    }

    /** Annonce une première fois (une seule par monde). detail = nom de la bénédiction. */
    static boolean premiere(MinecraftServer s, Component joueur, String cle, Component detail) {
        if (!donnees(s).noter(cle)) return false;
        boolean benediction = cle.startsWith("benediction/");
        SurviePotes.LOG.info("[annonces] première fois sur le serveur : {} → {}", joueur.getString(), cle);
        if (!Reglages.ANNONCES_PREMIERES.get() || (benediction && !Reglages.ANNONCES_BENEDICTIONS.get())) return true;
        String k = "survie_potes.annonce.premiere." + (benediction ? "benediction" : cle);
        Component m = (detail == null ? Component.translatable(k, joueur) : Component.translatable(k, joueur, detail))
                .withStyle(ChatFormatting.GOLD);
        s.getPlayerList().broadcastSystemMessage(m, false);
        return true;
    }

    // ------------------------------------------------------------------ 1er démarrage : ce qui est déjà fait, sans annonce
    private static void demarrage(ServerStartedEvent e) {
        MinecraftServer s = e.getServer();
        Donnees d = donnees(s);
        if (d.initialise) {
            SurviePotes.LOG.info("[annonces] {} fait(s) déjà noté(s) dans ce monde", d.faits.size());
            return;
        }
        int avant = d.faits.size();
        int joueurs = 0;
        try {
            joueurs = initialiser(s, d);
        } catch (Throwable t) {
            SurviePotes.LOG.error("[annonces] lecture des données des joueurs impossible (rien n'est annoncé en retard pour autant)", t);
        }
        d.initialise = true;
        d.setDirty();
        SurviePotes.LOG.info("[annonces] 1er démarrage : {} fait(s) déjà accompli(s) noté(s) sans annonce (données de {} joueur(s)) : {}",
                d.faits.size() - avant, joueurs, d.faits);
    }

    private static int initialiser(MinecraftServer s, Donnees d) throws Exception {
        Set<String> joueurs = new TreeSet<>();
        // statistiques : boss tués (toutes les créatures tuées : sans risque), Briquet infernal fabriqué
        for (Path f : fichiers(s.getWorldPath(LevelResource.PLAYER_STATS_DIR), ".json")) {
            JsonObject stats = json(f).getAsJsonObject("stats");
            if (stats == null) continue;
            joueurs.add(nomFichier(f));
            JsonObject tues = stats.getAsJsonObject("minecraft:killed");
            if (tues != null) for (String id : tues.keySet()) if (tues.get(id).getAsInt() > 0) d.faits.add("boss/" + id);
            JsonObject faits = stats.getAsJsonObject("minecraft:crafted");
            if (faits != null && faits.has(BRIQUET.toString()) && faits.get(BRIQUET.toString()).getAsInt() > 0) d.faits.add("briquet");
        }
        // progrès : Nether (nether/root), End (end/root)
        for (Path f : fichiers(s.getWorldPath(LevelResource.PLAYER_ADVANCEMENTS_DIR), ".json")) {
            JsonObject a = json(f);
            joueurs.add(nomFichier(f));
            if (fait(a, "minecraft:nether/root")) d.faits.add("nether");
            if (fait(a, "minecraft:end/root")) d.faits.add("end");
        }
        // données des joueurs : bénédictions actives
        for (Path f : fichiers(s.getWorldPath(LevelResource.PLAYER_DATA_DIR), ".dat")) {
            CompoundTag t = NbtIo.readCompressed(f, NbtAccounter.unlimitedHeap());
            joueurs.add(nomFichier(f));
            ListTag effets = t.getList("active_effects", Tag.TAG_COMPOUND);
            for (int i = 0; i < effets.size(); i++) {
                ResourceLocation id = ResourceLocation.tryParse(effets.getCompound(i).getString("id"));
                if (id != null && "ancient_remnants".equals(id.getNamespace()) && BENEDICTIONS.contains(id.getPath()))
                    d.faits.add("benediction/" + id.getPath());
            }
        }
        return joueurs.size();
    }

    private static List<Path> fichiers(Path dossier, String fin) throws Exception {
        if (!Files.isDirectory(dossier)) return List.of();
        try (Stream<Path> st = Files.list(dossier)) {
            return st.filter(p -> p.getFileName().toString().endsWith(fin)).sorted().toList();
        }
    }

    private static String nomFichier(Path f) {
        String n = f.getFileName().toString();
        return n.substring(0, n.lastIndexOf('.'));
    }

    private static JsonObject json(Path f) throws Exception {
        try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(r).getAsJsonObject();
        }
    }

    private static boolean fait(JsonObject a, String cle) {
        return a.has(cle) && a.get(cle).isJsonObject() && a.getAsJsonObject(cle).has("done")
                && a.getAsJsonObject(cle).get("done").getAsBoolean();
    }

    // ------------------------------------------------------------------ commandes de vérification (op 2, sous /survie_potes)
    public static LiteralArgumentBuilder<CommandSourceStack> commande() {
        return Commands.literal("annonces")
                .then(Commands.literal("voir").executes(c -> voir(c.getSource())))
                .then(Commands.literal("oublier").then(Commands.argument("cle", StringArgumentType.string())
                        .executes(c -> oublier(c.getSource(), StringArgumentType.getString(c, "cle")))))
                .then(Commands.literal("tuer").then(Commands.argument("joueur", StringArgumentType.string())
                        .then(Commands.argument("cibles", EntityArgument.entities())
                                .executes(c -> tuer(c.getSource(), StringArgumentType.getString(c, "joueur"), EntityArgument.getEntities(c, "cibles"))))))
                .then(Commands.literal("effet").then(Commands.argument("joueur", StringArgumentType.string())
                        .then(Commands.argument("effet", ResourceLocationArgument.id())
                                .executes(c -> effetEssai(c.getSource(), StringArgumentType.getString(c, "joueur"), ResourceLocationArgument.getId(c, "effet").toString())))))
                .then(Commands.literal("fabriquer").then(Commands.argument("joueur", StringArgumentType.string())
                        .then(Commands.argument("objet", ResourceLocationArgument.id())
                                .executes(c -> fabriquerEssai(c.getSource(), StringArgumentType.getString(c, "joueur"), ResourceLocationArgument.getId(c, "objet").toString())))))
                .then(Commands.literal("dimension").then(Commands.argument("joueur", StringArgumentType.string())
                        .then(Commands.argument("dimension", ResourceLocationArgument.id())
                                .executes(c -> dimensionEssai(c.getSource(), StringArgumentType.getString(c, "joueur"), ResourceLocationArgument.getId(c, "dimension").toString())))));
    }

    private static ServerPlayer faux(CommandSourceStack src, String nom) {
        UUID uuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + nom).getBytes(StandardCharsets.UTF_8));
        return FakePlayerFactory.get(src.getServer().overworld(), new GameProfile(uuid, nom));
    }

    private static int voir(CommandSourceStack src) {
        Donnees d = donnees(src.getServer());
        SurviePotes.LOG.info("[annonces voir] initialisé={} ; {} fait(s) : {}", d.initialise, d.faits.size(), d.faits);
        src.sendSuccess(() -> Component.literal(d.faits.size() + " fait(s) noté(s) (liste dans le log)"), false);
        return d.faits.size();
    }

    private static int oublier(CommandSourceStack src, String cle) {
        Donnees d = donnees(src.getServer());
        boolean ok = d.faits.remove(cle);
        d.setDirty();
        src.sendSuccess(() -> Component.literal(ok ? "Oublié : " + cle : "Pas noté : " + cle), true);
        return ok ? 1 : 0;
    }

    /** Fait mourir les cibles « tuées par » un joueur factice (même événement que dans le jeu : LivingDeathEvent). */
    private static int tuer(CommandSourceStack src, String nom, java.util.Collection<? extends Entity> cibles) {
        ServerPlayer fp = faux(src, nom);
        int n = 0;
        for (Entity e : cibles) {
            if (!(e instanceof LivingEntity l) || !l.isAlive()) continue;
            l.setHealth(0);
            l.die(l.damageSources().playerAttack(fp));
            l.discard();
            n++;
        }
        int total = n;
        src.sendSuccess(() -> Component.literal(total + " créature(s) tuée(s) par " + nom), true);
        return n;
    }

    /** Pose un effet sur un joueur factice (même événement que dans le jeu : MobEffectEvent.Added). */
    private static int effetEssai(CommandSourceStack src, String nom, String effet) {
        ResourceLocation id = ResourceLocation.tryParse(effet);
        Holder<MobEffect> h = id == null ? null : src.getServer().registryAccess().registryOrThrow(Registries.MOB_EFFECT)
                .getHolder(ResourceKey.create(Registries.MOB_EFFECT, id)).orElse(null);
        if (h == null) {
            src.sendFailure(Component.literal("Effet inconnu : " + effet));
            return 0;
        }
        ServerPlayer fp = faux(src, nom);
        fp.addEffect(new MobEffectInstance(h, 200));
        fp.removeAllEffects();
        src.sendSuccess(() -> Component.literal("Effet " + effet + " posé sur " + nom), true);
        return 1;
    }

    /** Lance l'événement « objet fabriqué » pour un joueur factice (comme la case résultat de l'établi). */
    private static int fabriquerEssai(CommandSourceStack src, String nom, String objet) {
        ResourceLocation id = ResourceLocation.tryParse(objet);
        var item = id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        if (item == null) {
            src.sendFailure(Component.literal("Objet inconnu : " + objet));
            return 0;
        }
        NeoForge.EVENT_BUS.post(new PlayerEvent.ItemCraftedEvent(faux(src, nom), new ItemStack(item), new SimpleContainer(9)));
        src.sendSuccess(() -> Component.literal(objet + " « fabriqué » par " + nom), true);
        return 1;
    }

    /** Lance l'événement « changement de dimension » pour un joueur factice (Overworld → dimension). */
    private static int dimensionEssai(CommandSourceStack src, String nom, String dim) {
        ResourceLocation id = ResourceLocation.tryParse(dim);
        if (id == null) return 0;
        NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerChangedDimensionEvent(faux(src, nom), Level.OVERWORLD,
                ResourceKey.create(Registries.DIMENSION, id)));
        src.sendSuccess(() -> Component.literal(nom + " « entre » dans " + dim), true);
        return 1;
    }
}
