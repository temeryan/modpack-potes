package fr.survie.potes.echanges;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import fr.survie.potes.SurviePotes;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Vérification / données (op) : /survie_potes echanges export
 * Relève les VRAIS échanges du serveur (créateur 2026-12-12, pages JEI « Vendu par / Acheté par ») :
 * - villageois : pour chaque métier × niveau 1–5, chaque « ItemListing » de VillagerTrades.TRADES (déjà complété par tous les mods
 *   via VillagerTradesEvent : Moonlight/Sawmill, More Villagers, Farmer's Delight…) est tiré {@value #TIRAGES} fois avec un villageois
 *   factice de ce métier (type de village changé à chaque tirage) ;
 * - marchand ambulant : listes « courantes » (1) et « rares » (2) de WANDERING_TRADER_TRADES (complétées par WandererTradesEvent) ;
 * - autres marchands (ex. Prêtre d'Iron's) : chaque type de créature non vanilla qui est un « Merchant » est créé (jamais ajouté au monde)
 *   {@value #TIRAGES_MARCHANDS} fois et ses getOffers() sont lus.
 * Résultat : config/survie_potes_echanges.json (lu par outils/infos_jei.py). Travail réparti sur les ticks (≈ 40 ms par tick) ;
 * un échange lent (cartes au trésor : recherche de structure) n'est tiré que {@value #TIRAGES_LENTS} fois.
 */
public final class Echanges {
    private Echanges() {}

    static final int TIRAGES = 40, TIRAGES_LENTS = 2, TIRAGES_MARCHANDS = 10;

    /** une source d'échanges à tirer */
    private static final class Tache {
        final String marchand, metier, liste;
        final int niveau;
        final VillagerTrades.ItemListing listing;   // null = créature marchande (getOffers)
        final EntityType<?> type;
        int restants;
        Tache(String marchand, String metier, int niveau, String liste, VillagerTrades.ItemListing listing, EntityType<?> type, int n) {
            this.marchand = marchand; this.metier = metier; this.niveau = niveau; this.liste = liste;
            this.listing = listing; this.type = type; this.restants = n;
        }
    }

    /** offres identiques (mêmes objets) regroupées, quantités min–max */
    private static final class Offre {
        String marchand, metier, liste, a, b, r;
        int niveau, vu, sur, aMin = Integer.MAX_VALUE, aMax, bMin = Integer.MAX_VALUE, bMax, rMin = Integer.MAX_VALUE, rMax;
    }

    private static ArrayDeque<Tache> file;
    private static Map<String, Offre> offres;
    private static Map<String, Integer> tiragesParSource;
    private static TreeSet<String> lents, erreurs;
    private static CommandSourceStack demandeur;
    private static Villager villageois;
    private static WanderingTrader ambulant;
    private static List<VillagerType> types;
    private static int nbTaches;

    public static LiteralArgumentBuilder<CommandSourceStack> commande() {
        return Commands.literal("echanges").then(Commands.literal("export").executes(c -> lancer(c.getSource())));
    }

    private static int lancer(CommandSourceStack src) {
        if (file != null) { src.sendFailure(Component.literal("Export des échanges déjà en cours")); return 0; }
        ServerLevel level = src.getServer().overworld();
        BlockPos spawn = level.getSharedSpawnPos();
        villageois = EntityType.VILLAGER.create(level);
        ambulant = EntityType.WANDERING_TRADER.create(level);
        if (villageois == null || ambulant == null) { src.sendFailure(Component.literal("Impossible de créer un villageois factice")); return 0; }
        villageois.setPos(spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5);
        ambulant.setPos(spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5);
        types = new ArrayList<>();
        BuiltInRegistries.VILLAGER_TYPE.forEach(types::add);
        file = new ArrayDeque<>();
        offres = new TreeMap<>();
        tiragesParSource = new TreeMap<>();
        lents = new TreeSet<>();
        erreurs = new TreeSet<>();
        demandeur = src;
        for (Map.Entry<VillagerProfession, it.unimi.dsi.fastutil.ints.Int2ObjectMap<VillagerTrades.ItemListing[]>> e : VillagerTrades.TRADES.entrySet()) {
            String metier = String.valueOf(BuiltInRegistries.VILLAGER_PROFESSION.getKey(e.getKey()));
            for (var niv : e.getValue().int2ObjectEntrySet()) {
                for (VillagerTrades.ItemListing l : niv.getValue()) {
                    if (l != null) file.add(new Tache("minecraft:villager", metier, niv.getIntKey(), "", l, null, TIRAGES));
                }
            }
        }
        for (var niv : VillagerTrades.WANDERING_TRADER_TRADES.int2ObjectEntrySet()) {
            String liste = niv.getIntKey() == 1 ? "courant" : niv.getIntKey() == 2 ? "rare" : String.valueOf(niv.getIntKey());
            for (VillagerTrades.ItemListing l : niv.getValue()) {
                if (l != null) file.add(new Tache("minecraft:wandering_trader", "", 0, liste, l, null, TIRAGES));
            }
        }
        for (EntityType<?> t : BuiltInRegistries.ENTITY_TYPE) {
            var id = BuiltInRegistries.ENTITY_TYPE.getKey(t);
            if (id.getNamespace().equals("minecraft")) continue;
            Entity ent;
            try {
                ent = t.create(level);
            } catch (Throwable ex) {
                continue;
            }
            if (ent == null) continue;
            boolean marchand = ent instanceof Merchant && ent.getClass() != Villager.class && ent.getClass() != WanderingTrader.class;
            ent.discard();
            if (marchand) file.add(new Tache(id.toString(), "", 0, "", null, t, TIRAGES_MARCHANDS));
        }
        nbTaches = file.size();
        SurviePotes.LOG.info("[echanges] export lancé : {} sources d'échanges", nbTaches);
        src.sendSuccess(() -> Component.literal("Export des échanges lancé (" + nbTaches + " sources) ; résultat dans config/survie_potes_echanges.json"), true);
        return nbTaches;
    }

    public static void tick(ServerTickEvent.Post e) {
        if (file == null) return;
        long fin = System.nanoTime() + 40_000_000L;
        RandomSource rnd = RandomSource.create();
        while (!file.isEmpty() && System.nanoTime() < fin) {
            Tache t = file.peek();
            String source = t.listing != null ? t.listing.getClass().getName() : t.marchand;
            long debut = System.nanoTime();
            try {
                if (t.listing != null) {
                    int sur = TIRAGES;
                    Entity marchand;
                    if (t.marchand.equals("minecraft:villager")) {
                        VillagerType type = types.get(t.restants % types.size());
                        VillagerProfession p = BuiltInRegistries.VILLAGER_PROFESSION.get(net.minecraft.resources.ResourceLocation.parse(t.metier));
                        villageois.setVillagerData(new VillagerData(type, p, Math.max(1, Math.min(5, t.niveau))));
                        marchand = villageois;
                    } else {
                        marchand = ambulant;
                    }
                    MerchantOffer o = t.listing.getOffer(marchand, rnd);
                    if (o != null) noter(t, o, sur);
                    else erreurs.add("aucune offre (null) : " + source);
                } else {
                    Entity ent = t.type.create(e.getServer().overworld());
                    if (ent instanceof Merchant m) {
                        for (MerchantOffer o : m.getOffers()) noter(t, o, TIRAGES_MARCHANDS);
                    }
                    if (ent != null) ent.discard();
                }
            } catch (Throwable ex) {
                erreurs.add(source + " : " + ex);
                t.restants = 1;
            }
            long ms = (System.nanoTime() - debut) / 1_000_000L;
            if (ms > 300 && t.restants > TIRAGES_LENTS) {
                lents.add(source + " (" + ms + " ms)");
                t.restants = TIRAGES_LENTS;
            }
            if (--t.restants <= 0) file.poll();
        }
        if (file.isEmpty()) ecrire();
    }

    private static String cle(ItemStack s) {
        return s.isEmpty() ? "" : String.valueOf(BuiltInRegistries.ITEM.getKey(s.getItem()));
    }

    private static void noter(Tache t, MerchantOffer o, int sur) {
        ItemStack a = o.getBaseCostA(), b = o.getCostB(), r = o.getResult();
        if (a.isEmpty() || r.isEmpty()) return;
        String k = String.join("|", t.marchand, t.metier, String.valueOf(t.niveau), t.liste, cle(a), cle(b), cle(r));
        Offre f = offres.computeIfAbsent(k, x -> {
            Offre n = new Offre();
            n.marchand = t.marchand; n.metier = t.metier; n.niveau = t.niveau; n.liste = t.liste;
            n.a = cle(a); n.b = cle(b); n.r = cle(r);
            return n;
        });
        f.vu++;
        f.sur = sur;
        f.aMin = Math.min(f.aMin, a.getCount()); f.aMax = Math.max(f.aMax, a.getCount());
        if (!b.isEmpty()) { f.bMin = Math.min(f.bMin, b.getCount()); f.bMax = Math.max(f.bMax, b.getCount()); }
        f.rMin = Math.min(f.rMin, r.getCount()); f.rMax = Math.max(f.rMax, r.getCount());
    }

    private static void ecrire() {
        JsonObject racine = new JsonObject();
        racine.addProperty("version", 1);
        racine.addProperty("sources", nbTaches);
        JsonArray liste = new JsonArray();
        for (Offre f : offres.values()) {
            JsonObject j = new JsonObject();
            j.addProperty("marchand", f.marchand);
            if (!f.metier.isEmpty()) j.addProperty("metier", f.metier);
            if (f.niveau > 0) j.addProperty("niveau", f.niveau);
            if (!f.liste.isEmpty()) j.addProperty("liste", f.liste);
            JsonArray achat = new JsonArray();
            achat.add(objet(f.a, f.aMin, f.aMax));
            if (!f.b.isEmpty()) achat.add(objet(f.b, f.bMin, f.bMax));
            j.add("achat", achat);
            j.add("vente", objet(f.r, f.rMin, f.rMax));
            j.addProperty("vu", f.vu);
            j.addProperty("tirages", f.sur);
            liste.add(j);
        }
        racine.add("offres", liste);
        JsonArray l = new JsonArray();
        lents.forEach(l::add);
        racine.add("lents", l);
        JsonArray er = new JsonArray();
        erreurs.forEach(er::add);
        racine.add("erreurs", er);
        Path p = FMLPaths.CONFIGDIR.get().resolve("survie_potes_echanges.json");
        int n = offres.size();
        try (Writer w = Files.newBufferedWriter(p, StandardCharsets.UTF_8)) {
            new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(racine, w);
            SurviePotes.LOG.info("[echanges] export terminé : {} offres différentes, {} lentes, {} erreurs → {}", n, lents.size(), erreurs.size(), p);
            for (String s : lents) SurviePotes.LOG.info("[echanges] lent : {}", s);
            for (String s : erreurs) SurviePotes.LOG.warn("[echanges] {}", s);
            if (demandeur != null) demandeur.sendSuccess(() -> Component.literal("Échanges exportés : " + n + " offres → " + p), true);
        } catch (Exception ex) {
            SurviePotes.LOG.error("[echanges] écriture impossible : {}", p, ex);
        }
        file = null; offres = null; demandeur = null; villageois = null; ambulant = null;
    }

    private static JsonObject objet(String id, int min, int max) {
        JsonObject j = new JsonObject();
        j.addProperty("id", id);
        j.addProperty("min", min);
        j.addProperty("max", max);
        return j;
    }
}
