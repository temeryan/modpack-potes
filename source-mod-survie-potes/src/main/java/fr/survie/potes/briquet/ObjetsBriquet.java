package fr.survie.potes.briquet;

import fr.survie.potes.SurviePotes;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Briquet infernal (créateur 2026-12-11) : 3 fragments de boss Cataclysm (lâchés à chaque mort, voir
 * data/survie_potes/loot_modifiers) + briquet d'amadou → Briquet infernal, seul allumage qui ouvre un portail du Nether.
 */
public final class ObjetsBriquet {
    public static final DeferredRegister.Items OBJETS = DeferredRegister.createItems(SurviePotes.MODID);

    /** Fragment de boss : rare, ne brûle pas (ni lave ni feu), une ligne d'infobulle « où le trouver ». */
    public static final class Fragment extends Item {
        private final String origine;

        Fragment(String nom) {
            super(new Item.Properties().rarity(Rarity.RARE).fireResistant());
            this.origine = "item.survie_potes." + nom + ".origine";
        }

        @Override
        public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, List<Component> lignes, TooltipFlag flag) {
            lignes.add(Component.translatable(origine).withStyle(ChatFormatting.GRAY));
            lignes.add(Component.translatable("item.survie_potes.fragment.usage").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    public static final DeferredItem<Item> ECLAT_GEODE_ARDENTE = OBJETS.register("eclat_geode_ardente", () -> new Fragment("eclat_geode_ardente"));
    public static final DeferredItem<Item> BRAISE_GLADIATEUR = OBJETS.register("braise_gladiateur", () -> new Fragment("braise_gladiateur"));
    public static final DeferredItem<Item> GIVRE_COEUR_REVENANT = OBJETS.register("givre_coeur_revenant", () -> new Fragment("givre_coeur_revenant"));
    public static final DeferredItem<BriquetInfernal> BRIQUET_INFERNAL = OBJETS.register("briquet_infernal",
            () -> new BriquetInfernal(new Item.Properties().durability(BriquetInfernal.UTILISATIONS).rarity(Rarity.EPIC).fireResistant()));

    public static void brancher(IEventBus bus) {
        OBJETS.register(bus);
        bus.addListener(ObjetsBriquet::onglets);
    }

    private static void onglets(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) e.accept(BRIQUET_INFERNAL.get());
        if (e.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            e.accept(ECLAT_GEODE_ARDENTE.get());
            e.accept(BRAISE_GLADIATEUR.get());
            e.accept(GIVRE_COEUR_REVENANT.get());
        }
    }

    private ObjetsBriquet() {}
}
