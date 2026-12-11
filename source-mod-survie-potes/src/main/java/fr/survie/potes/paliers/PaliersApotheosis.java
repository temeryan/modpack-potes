package fr.survie.potes.paliers;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.shadowsoffire.apotheosis.Apoth;
import dev.shadowsoffire.apotheosis.tiers.WorldTier;
import dev.shadowsoffire.apotheosis.tiers.augments.AttributeAugment;
import dev.shadowsoffire.apotheosis.tiers.augments.TierAugment;
import dev.shadowsoffire.apotheosis.tiers.augments.TierAugmentRegistry;
import fr.survie.potes.Reglages;
import fr.survie.potes.SurviePotes;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Palier du monde d'Apotheosis selon la DIMENSION du joueur (créateur, 2026-12-11) : Nether → Ascension (3),
 * End → Apogée (5), le reste → Havre (1) ; réglage [paliers_apotheosis] de survie_potes-common.toml.
 * Classe chargée SEULEMENT si Apotheosis est installé (ModList.isLoaded("apotheosis") dans SurviePotes).
 *
 * On passe par WorldTier.setTier (comme la commande /apotheosis set_world_tier) : il retire les bonus « joueurs »
 * de l'ancien palier, met ceux du nouveau, prévient le client et compte la statistique « paliers activés »
 * (qui termine le tutoriel d'Apotheosis : sans elle, les objets à affixes restent « non identifiés »).
 * Appliqué à la connexion, au changement de dimension, à la réapparition, et vérifié toutes les 2 s
 * (un joueur qui changerait de palier par l'écran d'Apotheosis ou un op par commande est remis d'office).
 * Les monstres, eux, reçoivent les bonus du palier du joueur le PLUS PROCHE DANS LEUR DIMENSION au moment où ils
 * apparaissent (ApothMobEvents.finalizeMobSpawns, AdventureEvents.applyMissedTierAugments) : dans le Nether ce sont
 * des joueurs en Ascension, dans l'End en Apogée.
 */
public final class PaliersApotheosis {
    private PaliersApotheosis() {}

    private static final int PERIODE_TICKS = 40;
    private static int compteur = 0;
    private static List<? extends String> derniereListe = null;
    private static Map<String, String> table = Map.of();
    /** Bonus « éterna max » d'Apotheosis (plafond de la table d'enchantement par palier), coupés par notre pack de données. */
    private static final List<ResourceLocation> ETERNA_PALIERS = List.of(
            ResourceLocation.fromNamespaceAndPath("apotheosis", "haven/max_eterna"),
            ResourceLocation.fromNamespaceAndPath("apotheosis", "frontier/max_eterna"),
            ResourceLocation.fromNamespaceAndPath("apotheosis", "ascent/max_eterna"),
            ResourceLocation.fromNamespaceAndPath("apotheosis", "summit/max_eterna"),
            ResourceLocation.fromNamespaceAndPath("apotheosis", "pinnacle/max_eterna"));
    private static final ResourceLocation MAX_ETERNA = ResourceLocation.fromNamespaceAndPath("apothic_enchanting", "max_eterna");
    private static final ResourceLocation XP_GAGNEE = ResourceLocation.fromNamespaceAndPath("apothic_attributes", "experience_gained");

    public static void brancher() {
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> evenement(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> evenement(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> evenement(e.getEntity()));
        NeoForge.EVENT_BUS.addListener(PaliersApotheosis::tick);
        SurviePotes.LOG.info("Survie entre potes : palier du monde Apotheosis selon la dimension branché (connexion, changement de dimension, réapparition, vérification toutes les 2 s)");
    }

    private static void evenement(net.minecraft.world.entity.player.Player p) {
        if (p instanceof ServerPlayer sp && !(p instanceof FakePlayer)) appliquer(sp, true);
    }

    private static void tick(ServerTickEvent.Post e) {
        if (++compteur < PERIODE_TICKS) return;
        compteur = 0;
        for (ServerPlayer p : e.getServer().getPlayerList().getPlayers()) appliquer(p, true);
    }

    /** Palier voulu pour une dimension, d'après le réglage. */
    public static WorldTier palierPour(ServerLevel level) {
        List<? extends String> liste = Reglages.PALIERS_PAR_DIMENSION.get();
        if (liste != derniereListe) {
            table = Correspondance.lire(liste);
            derniereListe = liste;
        }
        String nom = Correspondance.palierPour(table, level.dimension().location().toString(), Reglages.PALIERS_DEFAUT.get());
        for (WorldTier t : WorldTier.values()) if (t.getSerializedName().equals(nom)) return t;
        return WorldTier.HAVEN;
    }

    /**
     * Met le joueur au palier de sa dimension (si besoin) et retire les restes de « éterna max ».
     * @return true si le palier a été (ré)activé
     */
    public static boolean appliquer(ServerPlayer p, boolean annoncer) {
        try {
            nettoyerEterna(p);
            if (!Reglages.PALIERS_ACTIVER.get()) return false;
            WorldTier cible = palierPour(p.serverLevel());
            WorldTier actuel = WorldTier.getTier(p);
            boolean tutoriel = WorldTier.isTutorialActive(p);
            if (actuel == cible && !tutoriel) return false;
            // setTier : bonus joueurs de l'ancien palier retirés, nouveaux appliqués, paquet au client, statistique +1
            WorldTier.setTier(p, cible);
            if (tutoriel) p.getStats().sendStats(p); // le client sait tout de suite que le tutoriel est fini (affixes lisibles)
            if (actuel != cible) {
                if (!(p instanceof FakePlayer))
                    SurviePotes.LOG.info("[paliers] {} : {} → {} ({})", p.getGameProfile().getName(), actuel.getSerializedName(),
                            cible.getSerializedName(), p.level().dimension().location());
                if (annoncer && Reglages.PALIERS_MESSAGE.get())
                    p.displayClientMessage(Component.translatable("survie_potes.palier.change", cible.toComponent(), cible.ordinal() + 1), true);
            }
            return true;
        } catch (Throwable t) {
            SurviePotes.LOG.error("Survie entre potes : palier du monde non appliqué à {}", p.getGameProfile().getName(), t);
            return false;
        }
    }

    /**
     * Les bonus d'attribut d'Apotheosis sont PERMANENTS (enregistrés dans le joueur) : un joueur qui avait déjà
     * « éterna max −70 » (Havre) le garderait après la coupure de ces bonus par notre pack de données (rien ne les retire).
     * On retire donc les modificateurs apotheosis:<palier>/max_eterna qui ne correspondent à AUCUN bonus chargé.
     */
    private static void nettoyerEterna(ServerPlayer p) {
        Holder<Attribute> attr = BuiltInRegistries.ATTRIBUTE.getHolder(MAX_ETERNA).orElse(null);
        if (attr == null) return;
        AttributeInstance inst = p.getAttribute(attr);
        if (inst == null) return;
        Set<ResourceLocation> charges = null;
        for (ResourceLocation id : ETERNA_PALIERS) {
            if (!inst.hasModifier(id)) continue;
            if (charges == null) charges = bonusJoueursCharges();
            if (charges.contains(id)) continue;
            inst.removeModifier(id);
            if (!(p instanceof FakePlayer))
                SurviePotes.LOG.info("[paliers] {} : ancien bonus {} retiré (table d'enchantement sans plafond de palier)", p.getGameProfile().getName(), id);
        }
    }

    private static Set<ResourceLocation> bonusJoueursCharges() {
        Set<ResourceLocation> s = new HashSet<>();
        for (WorldTier t : WorldTier.values())
            for (TierAugment a : TierAugmentRegistry.getAugments(t, TierAugment.Target.PLAYERS))
                if (a instanceof AttributeAugment aa) s.add(aa.id());
        return s;
    }

    // ------------------------------------------------------------------ commandes (op 2) : /survie_potes palier …

    public static LiteralArgumentBuilder<CommandSourceStack> commande() {
        return Commands.literal("palier")
                .then(Commands.literal("voir").then(Commands.argument("joueurs", EntityArgument.players())
                        .executes(c -> voir(c.getSource(), EntityArgument.getPlayers(c, "joueurs")))))
                .then(Commands.literal("bonus").executes(c -> bonus(c.getSource())))
                .then(Commands.literal("essai").then(Commands.argument("depart", DimensionArgument.dimension())
                        .then(Commands.argument("arrivee", DimensionArgument.dimension())
                                .executes(c -> essai(c.getSource(), DimensionArgument.getDimension(c, "depart"),
                                        DimensionArgument.getDimension(c, "arrivee"))))));
    }

    private static void dire(CommandSourceStack src, String texte) {
        SurviePotes.LOG.info("[paliers] {}", texte);
        src.sendSuccess(() -> Component.literal(texte), false);
    }

    static String etat(ServerPlayer p) {
        StringBuilder sb = new StringBuilder();
        sb.append(p.getGameProfile().getName()).append(" @ ").append(p.level().dimension().location())
          .append(" : palier=").append(WorldTier.getTier(p).getSerializedName())
          .append(" (voulu ").append(palierPour(p.serverLevel()).getSerializedName()).append(')')
          .append(", stat paliers activés=").append(p.getStats().getValue(Stats.CUSTOM.get(Apoth.Stats.WORLD_TIERS_ACTIVATED)))
          .append(", tutoriel=").append(WorldTier.isTutorialActive(p))
          .append(", bonus appliqués=").append(p.getData(Apoth.Attachments.TIER_AUGMENTS_APPLIED));
        attribut(sb, p, "max_eterna", BuiltInRegistries.ATTRIBUTE.getHolder(MAX_ETERNA).orElse(null));
        attribut(sb, p, "xp_gagnée", BuiltInRegistries.ATTRIBUTE.getHolder(XP_GAGNEE).orElse(null));
        attribut(sb, p, "chance", Attributes.LUCK);
        return sb.toString();
    }

    private static void attribut(StringBuilder sb, ServerPlayer p, String nom, Holder<Attribute> h) {
        AttributeInstance inst = h == null ? null : p.getAttribute(h);
        if (inst == null) { sb.append(", ").append(nom).append("=absent"); return; }
        sb.append(", ").append(nom).append('=').append(inst.getValue()).append(" (base ").append(inst.getBaseValue());
        List<String> mods = new ArrayList<>();
        for (AttributeModifier m : inst.getModifiers()) if (m.id().getNamespace().equals("apotheosis")) mods.add(m.id().getPath() + " " + m.amount());
        if (!mods.isEmpty()) sb.append(", ").append(String.join(", ", mods));
        sb.append(')');
    }

    private static int voir(CommandSourceStack src, java.util.Collection<ServerPlayer> joueurs) {
        for (ServerPlayer p : joueurs) dire(src, etat(p));
        return joueurs.size();
    }

    /** Liste des bonus de palier chargés (pour vérifier que les « max_eterna » ne le sont plus). */
    private static int bonus(CommandSourceStack src) {
        int n = 0;
        for (WorldTier t : WorldTier.values())
            for (TierAugment.Target cible : TierAugment.Target.values())
                for (TierAugment a : TierAugmentRegistry.getAugments(t, cible)) {
                    String id = a instanceof AttributeAugment aa ? aa.id().toString() : a.getClass().getSimpleName();
                    dire(src, t.getSerializedName() + " / " + cible.getSerializedName() + " : " + id);
                    n++;
                }
        dire(src, n + " bonus de palier chargés");
        return n;
    }

    /**
     * Essai SANS vrai joueur : un faux joueur NEUF (avec l'ancien « éterna max −70 » du Havre, à retirer) (jamais venu, statistique à 0 = tutoriel actif) arrive dans « départ »
     * (= connexion), puis passe dans « arrivée » (= changement de dimension), puis « choisit » Havre comme par l'écran
     * d'Apotheosis (même appel WorldTier.setTier que le paquet) et la vérification périodique le remet.
     */
    private static int essai(CommandSourceStack src, ServerLevel depart, ServerLevel arrivee) {
        FakePlayer fp = FakePlayerFactory.get(depart, new GameProfile(UUID.randomUUID(), "essai_palier"));
        try {
            // comme un joueur déjà venu avant la 1.5.0 : bonus « éterna max −70 » du Havre déjà posé (permanent)
            AttributeInstance eterna = BuiltInRegistries.ATTRIBUTE.getHolder(MAX_ETERNA).map(fp::getAttribute).orElse(null);
            if (eterna != null) eterna.addOrReplacePermanentModifier(new AttributeModifier(ETERNA_PALIERS.get(0), -70.0, AttributeModifier.Operation.ADD_VALUE));
            dire(src, "1. neuf      : " + etat(fp));
            appliquer(fp, false);
            dire(src, "2. connexion : " + etat(fp));
            fp.setServerLevel(arrivee);
            appliquer(fp, false);
            dire(src, "3. voyage    : " + etat(fp));
            WorldTier triche = WorldTier.getTier(fp) == WorldTier.HAVEN ? WorldTier.FRONTIER : WorldTier.HAVEN;
            WorldTier.setTier(fp, triche);
            dire(src, "4. choix " + triche.getSerializedName() + " : " + etat(fp));
            appliquer(fp, false);
            dire(src, "5. vérif 2 s : " + etat(fp));
        } finally {
            fp.setServerLevel(depart); // faux joueur gardé par FakePlayerFactory (on ne vide pas son cache : d'autres mods s'en servent)
        }
        return 1;
    }
}
