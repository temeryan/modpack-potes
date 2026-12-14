package fr.survie.potes.cartes;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import fr.survie.potes.Reglages;
import fr.survie.potes.SurviePotes;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import java.util.Optional;

/**
 * Carte du nid d'améthyste (décision du créateur 2026-12-14) : échange du cartographe Compagnon (niveau 3) :
 * N émeraudes + 1 boussole → carte d'exploration vers le nid d'améthyste de Cataclysm le plus proche (Crabe d'améthyste,
 * qui lâche l'Éclat de géode ardente du Briquet infernal). Copie de l'échange vanilla des cartes au trésor
 * (VillagerTrades.TreasureMapForEmeralds : recherche dans 100 tronçons, nids déjà « pris » par 2 cartes sautés).
 * Cible : tag de structures survie_potes:on_nid_amethyste_maps (= cataclysm:amethyst_nest, facultatif).
 * Rien n'est proposé si aucun nid n'est trouvé (comme vanilla) : le villageois a simplement un échange de moins.
 */
public final class CarteNidAmethyste {
    private CarteNidAmethyste() {}

    public static final TagKey<Structure> CIBLE = TagKey.create(Registries.STRUCTURE,
            ResourceLocation.fromNamespaceAndPath(SurviePotes.MODID, "on_nid_amethyste_maps"));
    public static final String NOM = "filled_map.survie_potes.nid_amethyste";
    static final ResourceKey<Structure> NID = ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath("cataclysm", "amethyst_nest"));

    public static void echanges(VillagerTradesEvent e) {
        if (e.getType() != VillagerProfession.CARTOGRAPHER || !Reglages.CARTE_NID.get()) return;
        e.getTrades().get(3).add(new Echange(Reglages.CARTE_NID_PRIX.get()));
        SurviePotes.LOG.info("Survie entre potes : « Carte du nid d'améthyste » ajoutée aux échanges du cartographe (niveau 3, {} émeraudes + boussole)",
                Reglages.CARTE_NID_PRIX.get());
    }

    /** Même chose que VillagerTrades.TreasureMapForEmeralds (classe non publique), cible et nom à nous. */
    public record Echange(int prix) implements VillagerTrades.ItemListing {
        @Override
        public MerchantOffer getOffer(Entity marchand, RandomSource r) {
            if (!(marchand.level() instanceof ServerLevel sl)) return null;
            ItemStack carte = carte(sl, marchand.blockPosition(), true);
            if (carte == null) return null;
            return new MerchantOffer(new ItemCost(Items.EMERALD, prix), Optional.of(new ItemCost(Items.COMPASS)), carte, 12, 10, 0.2F);
        }
    }

    /** Carte vers le nid le plus proche de pos (null si aucun dans 100 tronçons). */
    public static ItemStack carte(ServerLevel sl, BlockPos pos, boolean sauterConnus) {
        BlockPos cible = sl.findNearestMapStructure(CIBLE, pos, 100, sauterConnus);
        if (cible == null) return null;
        ItemStack carte = MapItem.create(sl, cible.getX(), cible.getZ(), (byte) 2, true, true);
        MapItem.renderBiomePreviewMap(sl, carte);
        MapItemSavedData.addTargetDecoration(carte, cible, "+", MapDecorationTypes.PURPLE_BANNER);
        carte.set(DataComponents.ITEM_NAME, Component.translatable(NOM));
        return carte;
    }

    // ---- vérification (op 2) : /survie_potes carte_nid essai <x> <z> → cible de la carte, puis génère la zone et dit si le nid existe vraiment
    public static LiteralArgumentBuilder<CommandSourceStack> commande() {
        return Commands.literal("carte_nid").then(Commands.literal("essai")
                .then(Commands.argument("x", IntegerArgumentType.integer()).then(Commands.argument("z", IntegerArgumentType.integer())
                        .executes(c -> essai(c.getSource(), IntegerArgumentType.getInteger(c, "x"), IntegerArgumentType.getInteger(c, "z"))))));
    }

    private static int essai(CommandSourceStack src, int x, int z) {
        ServerLevel sl = src.getServer().overworld();
        long t0 = System.currentTimeMillis();
        BlockPos cible = sl.findNearestMapStructure(CIBLE, new BlockPos(x, 64, z), 100, false);
        long t1 = System.currentTimeMillis();
        if (cible == null) {
            SurviePotes.LOG.info("[carte_nid] depuis {} {} : aucun nid dans 100 tronçons ({} ms)", x, z, t1 - t0);
            src.sendSuccess(() -> Component.literal("Aucun nid"), false);
            return 0;
        }
        Structure nid = sl.registryAccess().registryOrThrow(Registries.STRUCTURE).get(NID);
        ChunkPos cp = new ChunkPos(cible);
        // générer le tronçon de départ et ses voisins jusqu'au bout (le nid peut déborder)
        StructureStart debut = null;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) sl.getChunk(cp.x + dx, cp.z + dz, ChunkStatus.FULL, true);
        debut = sl.getChunk(cp.x, cp.z).getStartForStructure(nid);
        boolean vrai = debut != null && debut.isValid();
        int blocs = 0;
        String boite = "-";
        if (vrai) {
            var b = debut.getBoundingBox();
            boite = b.toString();
            for (int cx = b.minX() >> 4; cx <= b.maxX() >> 4; cx++)
                for (int cz = b.minZ() >> 4; cz <= b.maxZ() >> 4; cz++) sl.getChunk(cx, cz, ChunkStatus.FULL, true);
            for (BlockPos p : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ())) {
                var bs = sl.getBlockState(p);
                if (bs.is(net.minecraft.world.level.block.Blocks.AMETHYST_BLOCK) || bs.is(net.minecraft.world.level.block.Blocks.BUDDING_AMETHYST)) blocs++;
            }
        }
        var biome = sl.getBiome(new BlockPos(cible.getX(), 0, cible.getZ())).unwrapKey().map(k -> k.location().toString()).orElse("?");
        int dist = (int) Math.sqrt(cible.distSqr(new BlockPos(x, cible.getY(), z)));
        SurviePotes.LOG.info("[carte_nid] depuis {} {} : carte → {} {} ({} blocs, recherche {} ms) ; biome à y 0 : {} ; nid {} ; boîte {} ; {} blocs d'améthyste",
                x, z, cible.getX(), cible.getZ(), dist, t1 - t0, biome, vrai ? "PRÉSENT" : "ABSENT (fantôme)", boite, blocs);
        boolean ok = vrai;
        int nb = blocs;
        src.sendSuccess(() -> Component.literal("Carte → " + cible.getX() + " " + cible.getZ() + " : nid " + (ok ? "présent (" + nb + " blocs d'améthyste)" : "ABSENT")), false);
        return vrai ? 1 : 0;
    }
}
