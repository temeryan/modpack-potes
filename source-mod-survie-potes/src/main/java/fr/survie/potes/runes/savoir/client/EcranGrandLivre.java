package fr.survie.potes.runes.savoir.client;

import fr.survie.potes.SurviePotes;
import fr.survie.potes.runes.RecettesRunes;
import fr.survie.potes.runes.RecettesRunes.Recette;
import fr.survie.potes.runes.savoir.Savoir;
import io.redspace.ironsspellbooks.registries.ItemRegistry;
import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * CLIENT : le grand livre de la table (« Gris lunaire », d'après le Codex d'Ancient Remnants). Une double page par sort runique :
 * - sort jamais étudié : pages arrachées ;
 * - en partie connu : titre + sort de base au niveau max ; à droite le cercle de la table (centre = icône du sort de base,
 *   10 alvéoles dans l'ordre de l'interface) : rune connue = son caractère, rune requise inconnue = caractère pâle au hasard,
 *   alvéole inutile = vide ; texte d'étude illisible (police runique) ;
 * - complet : tous les détails du sort à gauche.
 */
public class EcranGrandLivre extends Screen {
    private static final ResourceLocation LIVRE = tex("grand_livre"), DECHIRE = tex("grand_livre_dechire"), CERCLE = tex("grand_livre_cercle");
    private static final Style RUNIQUE = Style.EMPTY.withFont(ResourceLocation.withDefaultNamespace("alt"));
    private static final int L = 350, H = 210, ENCRE = 0x3A3E54, PALE = 0x969CB0, CX = 244, CY = 96, RA = 40;
    private int page = 0, x0, y0;

    private static ResourceLocation tex(String n) { return ResourceLocation.fromNamespaceAndPath(SurviePotes.MODID, "textures/gui/" + n + ".png"); }

    public EcranGrandLivre() { super(Component.translatable("survie_potes.livre.titre")); }

    @Override
    protected void init() {
        x0 = (width - L) / 2; y0 = (height - H) / 2;
        int n = RecettesRunes.TOUTES.size();
        addRenderableWidget(new PageButton(x0 + L - 70, y0 + H - 24, true, b -> { if (page < n - 1) page++; }, true));
        addRenderableWidget(new PageButton(x0 + 46, y0 + H - 24, false, b -> { if (page > 0) page--; }, true));
    }

    @Override public boolean isPauseScreen() { return false; }

    /**
     * Le fond de l'écran (assombri, SANS le flou de Minecraft 1.21 — sinon le livre lui-même était flou) puis le livre ;
     * Screen.render dessine ensuite les boutons de page par-dessus.
     */
    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        renderTransparentBackground(g);
        Recette r = RecettesRunes.TOUTES.get(page);
        CompoundTag s = Savoir.CLIENT;
        boolean titre = Savoir.titreConnu(s, r.cle());
        g.blit(titre ? LIVRE : DECHIRE, x0, y0, 0, 0, L, H, 512, 256);
        if (titre) pages(g, r, s);
        String num = (page + 1) + " / " + RecettesRunes.TOUTES.size();
        g.drawString(font, num, x0 + L / 2 - font.width(num) / 2, y0 + H - 20, PALE, false);
    }

    private void pages(GuiGraphics g, Recette r, CompoundTag s) {
        List<Integer> connues = Savoir.runesConnues(s, r.cle());
        boolean complete = Savoir.complete(s, r);
        Random hasard = new Random(r.cle().hashCode());
        // --- page de gauche
        Component titre = Component.translatable("spell.survie_potes." + r.cle());
        g.drawString(font, titre, x0 + 60, y0 + 30, ENCRE, false);
        g.fill(x0 + 60, y0 + 41, x0 + 162, y0 + 42, PALE | 0xFF000000);
        g.renderItem(new ItemStack(ItemRegistry.SCROLL.get()), x0 + 60, y0 + 47);
        petit(g, r.base().get().getDisplayName(null), x0 + 80, y0 + 49, ENCRE);
        petit(g, Component.translatable("survie_potes.livre.niveau_max"), x0 + 80, y0 + 57, PALE);
        if (complete) {
            for (int i = 1; i <= r.lignes(); i++)
                petit(g, Component.translatable("survie_potes.livre." + r.cle() + "." + i), x0 + 60, y0 + 76 + (i - 1) * 9, i == 1 ? ENCRE : 0x585C70);
        } else {
            for (int l = 0; l < 9; l++) petit(g, charabia(hasard, 26), x0 + 60, y0 + 78 + l * 10, PALE);
        }
        // --- page de droite : le cercle de la table
        g.blit(CERCLE, x0 + CX - 64, y0 + CY - 64, 0, 0, 128, 128, 128, 128);
        for (int i = 0; i < 10; i++) {
            Character voulu = r.positions().get(i);
            if (voulu == null) continue;
            double a = -Math.PI / 2 + 2 * Math.PI * i / 10;
            int x = x0 + CX + (int) Math.round(RA * Math.cos(a)), y = y0 + CY + (int) Math.round(RA * Math.sin(a));
            boolean connue = connues.contains(i);
            char c = connue ? voulu : (char) ('a' + hasard.nextInt(26));
            MutableComponent ch = Component.literal(String.valueOf(c)).withStyle(RUNIQUE);
            g.drawString(font, ch, x - font.width(ch) / 2 + 1, y - 3, connue ? ENCRE : 0xB4B8C8, false);
        }
        g.blit(ResourceLocation.fromNamespaceAndPath("irons_spellbooks", "textures/gui/spell_icons/" + r.iconeBase() + ".png"),
                x0 + CX - 8, y0 + CY - 8, 0, 0, 16, 16, 16, 16);
        int nc = (int) r.positions().keySet().stream().filter(connues::contains).count();
        petit(g, Component.translatable("survie_potes.livre.compte", nc, r.positions().size()), x0 + CX - 22, y0 + CY + 62, ENCRE);
    }

    private static MutableComponent charabia(Random h, int n) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < n; i++) b.append(h.nextInt(6) == 0 ? ' ' : (char) ('a' + h.nextInt(26)));
        return Component.literal(b.toString()).withStyle(RUNIQUE);
    }

    /** texte à 75 % (les pages sont petites) */
    private void petit(GuiGraphics g, Component t, int x, int y, int coul) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(0.75F, 0.75F, 1);
        g.drawString(font, t, 0, 0, coul, false);
        g.pose().popPose();
    }
}
