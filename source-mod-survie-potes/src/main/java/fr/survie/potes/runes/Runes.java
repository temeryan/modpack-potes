package fr.survie.potes.runes;

import fr.survie.potes.SurviePotes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Runes originelles (créateur 2026-12-18) : 26 runes (une par lettre de l'alphabet d'enchantement) et la table des runes
 * (1 case centrale pour un parchemin d'Iron's + 10 alvéoles pour les runes). Les recettes de sorts « transcendants » ne sont
 * pas encore écrites : le marteau répond « aucune recette connue ». Pour l'instant : onglet créatif seulement (pas de craft).
 */
public final class Runes {
    public static final String LETTRES = "abcdefghijklmnopqrstuvwxyz";

    static final DeferredRegister.Blocks BLOCS = DeferredRegister.createBlocks(SurviePotes.MODID);
    static final DeferredRegister.Items OBJETS = DeferredRegister.createItems(SurviePotes.MODID);
    static final DeferredRegister<BlockEntityType<?>> ENTITES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, SurviePotes.MODID);
    static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, SurviePotes.MODID);
    static final DeferredRegister<CreativeModeTab> ONGLETS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SurviePotes.MODID);

    public static final List<DeferredItem<RuneOriginelle>> RUNES = new ArrayList<>();
    static {
        for (char l : LETTRES.toCharArray())
            RUNES.add(OBJETS.register("rune_" + l, () -> new RuneOriginelle(l, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON))));
    }

    public static final DeferredBlock<TableRunesBloc> TABLE = BLOCS.register("table_runes", () -> new TableRunesBloc(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(3.5f, 1200f).requiresCorrectToolForDrops()
                    .sound(SoundType.DEEPSLATE_BRICKS).noOcclusion()
                    .lightLevel(s -> s.getValue(TableRunesBloc.ACTIF) ? 7 : 0)));
    public static final DeferredItem<BlockItem> TABLE_OBJET = OBJETS.registerSimpleBlockItem("table_runes", TABLE, new Item.Properties().rarity(Rarity.EPIC));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TableRunesEntite>> TABLE_ENTITE = ENTITES.register("table_runes",
            () -> BlockEntityType.Builder.of(TableRunesEntite::new, TABLE.get()).build(null));
    public static final DeferredHolder<MenuType<?>, MenuType<TableRunesMenu>> TABLE_MENU = MENUS.register("table_runes",
            () -> IMenuTypeExtension.create(TableRunesMenu::new));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ONGLET = ONGLETS.register("runes_originelles", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.survie_potes.runes_originelles"))
            .icon(() -> new ItemStack(RUNES.get('o' - 'a').get()))
            .displayItems((p, out) -> {
                out.accept(TABLE_OBJET.get());
                for (DeferredItem<RuneOriginelle> r : RUNES) out.accept(r.get());
            }).build());

    public static void brancher(IEventBus bus) {
        BLOCS.register(bus);
        OBJETS.register(bus);
        ENTITES.register(bus);
        MENUS.register(bus);
        ONGLETS.register(bus);
        if (FMLEnvironment.dist.isClient()) fr.survie.potes.runes.client.RunesClient.brancher(bus);
    }

    private Runes() {}
}
