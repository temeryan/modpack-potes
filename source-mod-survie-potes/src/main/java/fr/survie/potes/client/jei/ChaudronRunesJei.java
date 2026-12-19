package fr.survie.potes.client.jei;

import com.mojang.blaze3d.vertex.PoseStack;
import fr.survie.potes.SurviePotes;
import fr.survie.potes.runes.Runes;
import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.fml.ModList;

/**
 * Greffon JEI (CLIENT, chargé seulement par JEI) : la recette des runes originelles au chaudron d'alchimiste, présentée comme
 * les recettes d'encres d'Iron's (même fond, même disposition : objet → encre → résultat, chaudron au-dessus), avec la chance.
 * Pierre runique vierge + 250 mB d'encre : commune 2 %, peu commune 6 %, rare 18 %, épique 45 %, légendaire 100 % ;
 * rune naissante + n'importe quelle encre : 100 %. Résultat : une des 26 runes, au hasard (JEI les fait défiler).
 */
@JeiPlugin
public final class ChaudronRunesJei implements IModPlugin {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(SurviePotes.MODID, "chaudron_runes");
    static final RecipeType<Recette> TYPE = RecipeType.create(SurviePotes.MODID, "chaudron_runes", Recette.class);
    static final String[] ENCRES = {"common_ink", "uncommon_ink", "rare_ink", "epic_ink", "legendary_ink"};
    static final int[] CHANCES = {2, 6, 18, 45, 100};

    record Recette(ItemStack entree, List<Fluid> encres, int chance) {}

    private static boolean actif() { return ModList.get().isLoaded("irons_spellbooks"); }
    private static Item objet(String id) { return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)); }

    @Override public ResourceLocation getPluginUid() { return ID; }

    @Override
    public void registerCategories(IRecipeCategoryRegistration reg) {
        if (actif()) reg.addRecipeCategories(new Categorie(reg.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration reg) {
        if (!actif()) return;
        List<Recette> l = new ArrayList<>();
        List<Fluid> toutes = new ArrayList<>();
        ItemStack vierge = new ItemStack(objet("irons_spellbooks:blank_rune"));
        for (int i = 0; i < ENCRES.length; i++) {
            Fluid f = BuiltInRegistries.FLUID.get(ResourceLocation.fromNamespaceAndPath("irons_spellbooks", ENCRES[i]));
            toutes.add(f);
            l.add(new Recette(vierge, List.of(f), CHANCES[i]));
        }
        l.add(new Recette(new ItemStack(Runes.RUNE_NAISSANTE.get()), toutes, 100));
        reg.addRecipes(TYPE, l);
        reg.addIngredientInfo(new ItemStack(Runes.NOTES_SAVOIR.get()), mezz.jei.api.constants.VanillaTypes.ITEM_STACK,
                Component.translatable("jei.survie_potes.notes.info"));
        reg.addIngredientInfo(new ItemStack(objet("irons_spellbooks:chained_book")), mezz.jei.api.constants.VanillaTypes.ITEM_STACK,
                Component.translatable("jei.survie_potes.livre_enchaine.info"));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration reg) {
        if (actif()) reg.addRecipeCatalyst(new ItemStack(objet("irons_spellbooks:alchemist_cauldron")), TYPE);
    }

    static final class Categorie implements IRecipeCategory<Recette> {
        private static final ResourceLocation FOND = ResourceLocation.fromNamespaceAndPath("irons_spellbooks", "textures/gui/jei_alchemist_cauldron.png");
        private final IDrawable icone;
        private final ItemStack chaudron = new ItemStack(objet("irons_spellbooks:alchemist_cauldron"));

        Categorie(IGuiHelper gui) { icone = gui.createDrawableItemStack(new ItemStack(Runes.RUNES.get('o' - 'a').get())); }

        @Override public RecipeType<Recette> getRecipeType() { return TYPE; }
        @Override public Component getTitle() { return Component.translatable("jei.survie_potes.chaudron_runes"); }
        @Override public IDrawable getIcon() { return icone; }
        @Override public int getWidth() { return 125; }
        @Override public int getHeight() { return 40; }

        @Override
        public void setRecipe(IRecipeLayoutBuilder b, Recette r, IFocusGroup focus) {
            b.addSlot(RecipeIngredientRole.INPUT, 1, 22).addItemStack(r.entree())
                    .addRichTooltipCallback((v, t) -> t.add(Component.translatable(r.chance() >= 100 ? "jei.survie_potes.chaudron_runes.sur" : "jei.survie_potes.chaudron_runes.echec").withStyle(ChatFormatting.GRAY)));
            var encre = b.addSlot(RecipeIngredientRole.INPUT, 55, 22);
            for (Fluid f : r.encres()) encre.addFluidStack(f, 250);
            encre.setFluidRenderer(250, false, 16, 16);
            List<ItemStack> runes = new ArrayList<>();
            for (var d : Runes.RUNES) runes.add(new ItemStack(d.get()));
            b.addSlot(RecipeIngredientRole.OUTPUT, 109, 22).addItemStacks(runes)
                    .addRichTooltipCallback((v, t) -> {
                        t.add(Component.translatable("jei.survie_potes.chaudron_runes.hasard").withStyle(ChatFormatting.LIGHT_PURPLE));
                        t.add(Component.translatable("jei.survie_potes.chaudron_runes.chance", r.chance()).withStyle(ChatFormatting.GOLD));
                    });
        }

        @Override
        public void draw(Recette r, IRecipeSlotsView vue, GuiGraphics g, double mx, double my) {
            g.blit(FOND, 0, 21, 0, 0, 125, 18, 256, 256);
            PoseStack ps = g.pose();                        // chaudron au-dessus, au centre (comme Iron's)
            ps.pushPose();
            ps.translate(62.5 - 11.2, 0, 0);
            ps.scale(1.4F, 1.4F, 1.4F);
            g.renderItem(chaudron, 0, 0);
            ps.popPose();
            String txt = r.chance() + " %";
            var font = Minecraft.getInstance().font;
            int coul = r.chance() >= 100 ? 0xB07000 : r.chance() >= 45 ? 0x8040C0 : 0x555555;   // lisible sur le fond gris clair de JEI
            g.drawString(font, txt, 117 - font.width(txt) / 2, 11, coul, false);
        }
    }
}
