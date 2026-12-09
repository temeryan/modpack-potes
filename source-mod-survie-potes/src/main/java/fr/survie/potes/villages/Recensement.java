package fr.survie.potes.villages;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import fr.survie.potes.SurviePotes;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Vérification (op) : /survie_potes villages recensement <rayon en blocs>
 * Parcourt les emplacements possibles de villages (vanilla « minecraft:villages » et Towns and Towers « towns_and_towers:towns »)
 * autour de la position, génère seulement l'étape « départs de structures » des tronçons concernés (pas le terrain complet)
 * et compte, par type de village, les villages et leurs maisons prêtre / charpentier / More Villagers. Résultat dans le log.
 * Travail réparti sur les ticks (≈ 30 ms par tick) : le serveur reste fluide.
 * /survie_potes villages ici : liste les bâtiments du village où l'on se trouve (avec leurs coordonnées).
 */
public final class Recensement {
    private Recensement() {}

    private static final String[] JEUX = {"minecraft:villages", "towns_and_towers:towns"};

    private record Tache(ServerLevel level, ChunkPos chunk, StructureSet set) {}

    private static final class Bilan {
        int villages, batiments, avecPretre, avecCharpentier, avecMV;
        final Map<Famille, Integer> maisons = new EnumMap<>(Famille.class);
        int maxPretre, maxCharpentier;
    }

    private static ArrayDeque<Tache> file;
    private static Map<String, Bilan> bilans;
    private static CommandSourceStack demandeur;
    private static int total;
    private static final List<String> exemples = new ArrayList<>();

    public static LiteralArgumentBuilder<CommandSourceStack> commande() {
        return Commands.literal("villages")
                .then(Commands.literal("recensement")
                        .then(Commands.argument("rayon", IntegerArgumentType.integer(256, 40000))
                                .executes(c -> lancer(c.getSource(), IntegerArgumentType.getInteger(c, "rayon")))))
                .then(Commands.literal("ici").executes(c -> ici(c.getSource())));
    }

    private static int lancer(CommandSourceStack src, int rayon) {
        if (file != null) { src.sendFailure(Component.literal("Recensement déjà en cours")); return 0; }
        ServerLevel level = src.getLevel();
        var etat = level.getChunkSource().getGeneratorState();
        long graine = etat.getLevelSeed();
        BlockPos centre = BlockPos.containing(src.getPosition());
        int cx = centre.getX() >> 4, cz = centre.getZ() >> 4, rc = rayon >> 4;
        file = new ArrayDeque<>();
        for (String id : JEUX) {
            var holder = level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).getHolder(ResourceLocation.parse(id));
            if (holder.isEmpty()) continue;
            StructureSet set = holder.get().value();
            if (!(set.placement() instanceof RandomSpreadStructurePlacement rsp)) continue;
            int sp = rsp.spacing();
            for (int gx = Math.floorDiv(cx - rc, sp); gx <= Math.floorDiv(cx + rc, sp); gx++) {
                for (int gz = Math.floorDiv(cz - rc, sp); gz <= Math.floorDiv(cz + rc, sp); gz++) {
                    ChunkPos p = rsp.getPotentialStructureChunk(graine, gx * sp, gz * sp);
                    if (Math.abs(p.x - cx) > rc || Math.abs(p.z - cz) > rc) continue;
                    if (!rsp.isStructureChunk(etat, p.x, p.z)) continue;
                    file.add(new Tache(level, p, set));
                }
            }
        }
        bilans = new TreeMap<>();
        exemples.clear();
        demandeur = src;
        total = file.size();
        src.sendSuccess(() -> Component.literal("Recensement : " + total + " emplacements possibles de villages dans un rayon de " + rayon
                + " blocs (résultat dans le log du serveur)"), true);
        return total;
    }

    public static void tick(ServerTickEvent.Post e) {
        if (file == null) return;
        long fin = System.nanoTime() + 30_000_000L;
        while (!file.isEmpty() && System.nanoTime() < fin) {
            Tache t = file.poll();
            ChunkAccess chunk = t.level().getChunk(t.chunk().x, t.chunk().z, ChunkStatus.STRUCTURE_STARTS, true);
            for (var s : t.set().structures()) {
                Structure st = s.structure().value();
                StructureStart start = chunk.getStartForStructure(st);
                if (start == null || !start.isValid()) continue;
                String nom = String.valueOf(t.level().registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(st));
                compter(nom, start);
            }
            if ((total - file.size()) % 200 == 0) SurviePotes.LOG.info("[recensement] {}/{}", total - file.size(), total);
        }
        if (file.isEmpty()) {
            file = null;
            ecrire();
        }
    }

    private static void compter(String nom, StructureStart start) {
        Bilan b = bilans.computeIfAbsent(nom, k -> new Bilan());
        b.villages++;
        Map<Famille, Integer> ici = new EnumMap<>(Famille.class);
        for (StructurePiece piece : start.getPieces()) {
            if (!(piece instanceof PoolElementStructurePiece p)) continue;
            b.batiments++;
            Famille f = Famille.de(p.getElement());
            if (f == null) continue;
            ici.merge(f, 1, Integer::sum);
            b.maisons.merge(f, 1, Integer::sum);
            if (exemples.size() < 60) {
                var bb = p.getBoundingBox();
                exemples.add(nom + " " + Famille.modele(p.getElement()) + " @ " + bb.minX() + " " + bb.minY() + " " + bb.minZ()
                        + " → " + bb.maxX() + " " + bb.maxY() + " " + bb.maxZ());
            }
        }
        if (ici.containsKey(Famille.PRETRE)) b.avecPretre++;
        if (ici.containsKey(Famille.CHARPENTIER)) b.avecCharpentier++;
        if (ici.containsKey(Famille.MORE_VILLAGERS)) b.avecMV++;
        b.maxPretre = Math.max(b.maxPretre, ici.getOrDefault(Famille.PRETRE, 0));
        b.maxCharpentier = Math.max(b.maxCharpentier, ici.getOrDefault(Famille.CHARPENTIER, 0));
    }

    private static void ecrire() {
        StringBuilder sb = new StringBuilder("[recensement] résultat (village : nb ; pièces ; avec prêtre ; avec charpentier ; avec More Villagers ;"
                + " maisons prêtre/charpentier/MV ; max prêtre/charpentier dans un village)");
        Bilan tt = new Bilan(), va = new Bilan();
        for (var e : bilans.entrySet()) {
            Bilan b = e.getValue();
            sb.append('\n').append(ligne(e.getKey(), b));
            Bilan g = e.getKey().startsWith("towns_and_towers:") ? tt : va;
            g.villages += b.villages; g.batiments += b.batiments; g.avecPretre += b.avecPretre; g.avecCharpentier += b.avecCharpentier;
            g.avecMV += b.avecMV;
            for (var m : b.maisons.entrySet()) g.maisons.merge(m.getKey(), m.getValue(), Integer::sum);
            g.maxPretre = Math.max(g.maxPretre, b.maxPretre); g.maxCharpentier = Math.max(g.maxCharpentier, b.maxCharpentier);
        }
        sb.append("\nTOTAL vanilla ").append(ligne("", va)).append("\nTOTAL Towns and Towers ").append(ligne("", tt));
        sb.append("\nExemples :");
        for (String x : exemples) sb.append("\n  ").append(x);
        SurviePotes.LOG.info(sb.toString());
        if (demandeur != null) {
            String court = "Recensement fini — vanilla : " + va.villages + " villages, prêtre " + pct(va.avecPretre, va.villages)
                    + ", charpentier " + pct(va.avecCharpentier, va.villages) + " ; Towns and Towers : " + tt.villages + " villages, prêtre "
                    + pct(tt.avecPretre, tt.villages) + ", charpentier " + pct(tt.avecCharpentier, tt.villages) + ", More Villagers "
                    + pct(tt.avecMV, tt.villages) + " (détail dans le log)";
            demandeur.sendSuccess(() -> Component.literal(court), true);
        }
        demandeur = null;
    }

    private static String ligne(String nom, Bilan b) {
        return nom + " : " + b.villages + " ; " + b.batiments + " ; " + b.avecPretre + " (" + pct(b.avecPretre, b.villages) + ") ; "
                + b.avecCharpentier + " (" + pct(b.avecCharpentier, b.villages) + ") ; " + b.avecMV + " (" + pct(b.avecMV, b.villages) + ") ; "
                + b.maisons.getOrDefault(Famille.PRETRE, 0) + "/" + b.maisons.getOrDefault(Famille.CHARPENTIER, 0) + "/"
                + b.maisons.getOrDefault(Famille.MORE_VILLAGERS, 0) + " ; max " + b.maxPretre + "/" + b.maxCharpentier;
    }

    private static String pct(int a, int n) {
        return n == 0 ? "-" : Math.round(100.0 * a / n) + " %";
    }

    private static int ici(CommandSourceStack src) {
        ServerLevel level = src.getLevel();
        BlockPos pos = BlockPos.containing(src.getPosition());
        int n = 0;
        StringBuilder sb = new StringBuilder("[villages ici] " + pos.toShortString());
        for (var e : level.structureManager().getAllStructuresAt(pos).entrySet()) {
            for (long ref : e.getValue()) {
                ChunkPos cp = new ChunkPos(ref);
                StructureStart start = level.getChunk(cp.x, cp.z, ChunkStatus.STRUCTURE_STARTS, true).getStartForStructure(e.getKey());
                if (start == null || !start.isValid()) continue;
                sb.append("\n").append(level.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(e.getKey()));
                for (StructurePiece piece : start.getPieces()) {
                    if (!(piece instanceof PoolElementStructurePiece p)) continue;
                    var bb = p.getBoundingBox();
                    Famille f = Famille.de(p.getElement());
                    sb.append("\n  ").append(f == null ? "" : "★ ").append(Famille.modele(p.getElement())).append(" @ ")
                      .append(bb.minX()).append(' ').append(bb.minY()).append(' ').append(bb.minZ()).append(" → ")
                      .append(bb.maxX()).append(' ').append(bb.maxY()).append(' ').append(bb.maxZ());
                    if (f != null) n++;
                }
            }
        }
        SurviePotes.LOG.info(sb.toString());
        int total = n;
        src.sendSuccess(() -> Component.literal(total + " maison(s) prêtre/charpentier/More Villagers ici (liste dans le log)"), false);
        return n;
    }
}
