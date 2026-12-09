package fr.survie.potes.villages;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;

/**
 * Pendant l'assemblage d'un village (jigsaw), à chaque tirage d'une liste de bâtiments (appelé par JigsawPlacerMixin) :
 * - prêtre / charpentier : chaque village est « tiré au sort » une fois (d'après la position de sa place centrale, donc toujours
 *   le même résultat pour un même monde) : X % des villages en reçoivent un, les autres aucun. Dans un village tiré, tant que la
 *   maison n'est pas posée, elle passe en tête de liste (elle se pose au premier emplacement libre assez grand, souvent près du centre) ;
 * - plafond « au plus N par village » ;
 * - More Villagers : plafond facultatif « au plus N fois la même maison ».
 * Vaut pour tous les villages (vanilla, Towns and Towers…), y compris la maison du prêtre qu'Iron's ajoute lui-même.
 */
public final class Plafonds {
    /** Lus au démarrage du serveur (MaisonsVillages.injecter). pct = 100 → pas de tirage ; max = 0 → pas de plafond. */
    static volatile boolean actif = false;
    static volatile int pctPretre = 100, pctCharpentier = 100, maxPretre = 0, maxCharpentier = 0, maxMemeMaisonMoreVillagers = 0;

    private Plafonds() {}

    public static List<StructurePoolElement> filtrer(List<StructurePoolElement> tirage, List<?> pieces, RandomSource random) {
        if (!actif || tirage.isEmpty() || pieces.isEmpty()) return tirage;
        boolean aPretre = false, aCharp = false, aMV = false;
        for (StructurePoolElement e : tirage) {
            Famille f = Famille.de(e);
            if (f == Famille.PRETRE) aPretre = true;
            else if (f == Famille.CHARPENTIER) aCharp = true;
            else if (f == Famille.MORE_VILLAGERS) aMV = true;
        }
        if (!aPretre && !aCharp && !(aMV && maxMemeMaisonMoreVillagers > 0)) return tirage;

        int pretres = 0, charpentiers = 0;
        List<String> modelesMV = new ArrayList<>();
        for (Object o : pieces) {
            if (o instanceof PoolElementStructurePiece p) {
                Famille f = Famille.de(p.getElement());
                if (f == Famille.PRETRE) pretres++;
                else if (f == Famille.CHARPENTIER) charpentiers++;
                else if (f == Famille.MORE_VILLAGERS) modelesMV.add(Famille.modele(p.getElement()));
            }
        }
        Object centre = pieces.get(0);
        long cle = centre instanceof PoolElementStructurePiece p ? p.getPosition().asLong() : 0L;
        // 0 = retirer, 1 = laisser tel quel, 2 = mettre en tête
        int sortPretre = sort(aPretre, pretres, maxPretre, pctPretre, cle, 0x5EED_0001L, random);
        int sortCharp = sort(aCharp, charpentiers, maxCharpentier, pctCharpentier, cle, 0x5EED_0002L, random);

        List<StructurePoolElement> tete = new ArrayList<>();
        List<StructurePoolElement> reste = new ArrayList<>(tirage.size());
        for (StructurePoolElement e : tirage) {
            Famille f = Famille.de(e);
            int s = f == Famille.PRETRE ? sortPretre : f == Famille.CHARPENTIER ? sortCharp : 1;
            if (f == Famille.MORE_VILLAGERS && maxMemeMaisonMoreVillagers > 0) {
                String m = Famille.modele(e);
                int n = 0;
                for (String x : modelesMV) if (x.equals(m)) n++;
                if (n >= maxMemeMaisonMoreVillagers) s = 0;
            }
            if (s == 2) tete.add(e);
            else if (s == 1) reste.add(e);
        }
        if (tete.isEmpty()) return reste;
        tete.addAll(reste);
        return tete;
    }

    private static int sort(boolean present, int deja, int max, int pct, long cle, long sel, RandomSource random) {
        if (!present) return 1;
        if (max > 0 && deja >= max) return 0;
        if (pct >= 100) return 1;
        if (!tire(cle, sel, pct)) return 0;
        return deja == 0 ? 2 : 1;
    }

    /** Tirage déterministe par village : vrai pour pct % des positions de place centrale. */
    static boolean tire(long cle, long sel, int pct) {
        long z = cle * 0x9E3779B97F4A7C15L + sel;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        z = z ^ (z >>> 31);
        return Math.floorMod(z, 100L) < pct;
    }
}
