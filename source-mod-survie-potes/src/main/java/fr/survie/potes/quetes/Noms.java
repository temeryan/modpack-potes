package fr.survie.potes.quetes;

import java.util.ArrayList;
import java.util.List;

/** Règle pure (testée sans Minecraft) : noms des joueurs par lignes de 4, virgule en fin de ligne s'il en reste. */
public final class Noms {
    public static final int PAR_LIGNE = 4;

    private Noms() {}

    public static List<String> parLignes(List<String> noms) {
        List<String> lignes = new ArrayList<>();
        for (int i = 0; i < noms.size(); i += PAR_LIGNE) {
            String morceau = String.join(", ", noms.subList(i, Math.min(i + PAR_LIGNE, noms.size())));
            if (i + PAR_LIGNE < noms.size()) morceau += ",";
            lignes.add(morceau);
        }
        return lignes;
    }
}
