package fr.survie.potes.runes.client;

import fr.survie.potes.SurviePotes;
import fr.survie.potes.runes.TableRunesMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Écran de la table des runes (texture runes/gui : cadre et inventaire de la Reforging Table d'Apotheosis + notre cercle magique). */
public class EcranTableRunes extends AbstractContainerScreen<TableRunesMenu> {
    private static final ResourceLocation FOND = tex("table_runes");
    private static final ResourceLocation MARTEAU = tex("table_runes_marteau"), LIVRE = tex("table_runes_livre");

    private static ResourceLocation tex(String n) {
        return ResourceLocation.fromNamespaceAndPath(SurviePotes.MODID, "textures/gui/" + n + ".png");
    }

    public EcranTableRunes(TableRunesMenu menu, Inventory inv, Component titre) {
        super(menu, inv, titre);
        imageWidth = 176;
        imageHeight = 266;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(new Bouton(leftPos + 12, topPos + 149, LIVRE, TableRunesMenu.BOUTON_LIVRE, "survie_potes.table_runes.bouton_livre"));
        addRenderableWidget(new Bouton(leftPos + 146, topPos + 149, MARTEAU, TableRunesMenu.BOUTON_MARTEAU, "survie_potes.table_runes.bouton_marteau"));
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        g.blit(FOND, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 384);
        // alvéole occupée : anneau allumé
        for (int i = 0; i < 10; i++) {
            if (menu.table.inv.getStackInSlot(i + 1).isEmpty()) continue;
            int[] a = TableRunesMenu.ALVEOLES[i];
            g.blit(FOND, leftPos + a[0] - 13, topPos + a[1] - 13, 176, 0, 26, 26, 256, 384);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        // pas de titre ni « Inventaire » : comme la Reforging Table, le cadre gravé suffit
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
    }

    /** Bouton 18×18 dans le style d'Apotheosis : 3 états empilés (normal, désactivé, survol). */
    private class Bouton extends AbstractButton {
        private final ResourceLocation tex;
        private final int id;

        Bouton(int x, int y, ResourceLocation tex, int id, String cle) {
            super(x, y, 18, 18, Component.translatable(cle));
            this.tex = tex;
            this.id = id;
            setTooltip(Tooltip.create(Component.translatable(cle)));
        }

        @Override
        public void onPress() {
            Minecraft mc = Minecraft.getInstance();
            if (id == TableRunesMenu.BOUTON_LIVRE && net.neoforged.fml.ModList.get().isLoaded("irons_spellbooks") && mc.player != null) {
                mc.player.closeContainer();                     // on ferme proprement la table, puis on ouvre le grand livre
                mc.setScreen(new fr.survie.potes.runes.savoir.client.EcranGrandLivre());
                return;
            }
            if (mc.gameMode != null) mc.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            int v = !active ? 18 : isHoveredOrFocused() ? 36 : 0;
            g.blit(tex, getX(), getY(), 0, v, 18, 18, 18, 54);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) { defaultButtonNarrationText(out); }
    }
}
