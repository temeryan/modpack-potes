package fr.survie.potes.zenalite;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import fr.survie.potes.Reglages;
import fr.survie.potes.SurviePotes;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Zénalite (créateur 2026-12-11) : les minerais du tag survie_potes:zenalite_ores ne se récoltent QU'AVEC une pioche du tag
 * survie_potes:pioches_zenalite (Forge infernale, Forge du Néant de Cataclysm). Toute autre pioche (et la main) :
 * - PlayerEvent.HarvestCheck → canHarvest = false : aucun objet lâché (Block.canHarvestBlock → EventHooks.doPlayerHarvestCheck,
 *   utilisé par ServerPlayerGameMode.destroyBlock) ET cassage ÷100 au lieu de ÷30 (BlockBehaviour.getDestroyProgress lit le
 *   même événement) ;
 * - PlayerEvent.BreakSpeed → la vitesse de l'outil est retirée (comme à mains nues : bonus/malus du joueur gardés : Célérité,
 *   Fatigue, eau, en l'air). Sans ça une pioche en netherite irait 9× plus vite que la main sur un bloc qu'elle ne récolte pas.
 * Les deux événements tournent côté serveur ET côté client (prédiction du cassage) : même résultat des deux côtés.
 */
public final class PiochesZenalite {
    public static final TagKey<Block> MINERAIS = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(SurviePotes.MODID, "zenalite_ores"));
    public static final TagKey<Item> PIOCHES = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(SurviePotes.MODID, "pioches_zenalite"));

    /** Vrai si ce bloc est un minerai de zénalite que l'outil en main ne peut pas miner (règle active). */
    static boolean refuse(BlockState state, ItemStack outil) {
        return Reglages.ZENALITE_PIOCHES.get() && state.is(MINERAIS) && !outil.is(PIOCHES);
    }

    public static void recolte(PlayerEvent.HarvestCheck e) {
        if (refuse(e.getTargetBlock(), e.getEntity().getMainHandItem())) e.setCanHarvest(false);
    }

    public static void vitesse(PlayerEvent.BreakSpeed e) {
        Player p = e.getEntity();
        if (!refuse(e.getState(), p.getMainHandItem())) return;
        // même calcul que Player.getDigSpeed pour la part « outil » : vitesse de l'objet (+ Efficacité si > 1)
        float outil = p.getInventory().getDestroySpeed(e.getState());
        if (outil > 1.0F) outil += (float) p.getAttributeValue(Attributes.MINING_EFFICIENCY);
        if (outil > 1.0F) e.setNewSpeed(e.getNewSpeed() / outil);
    }

    /** /survie_potes zenalite essai <pos> <objet> : pose un minerai de zénalite des abîmes en <pos>, puis un faux joueur
     *  (au sol, objet en main) : récolte autorisée ? temps de cassage (même code que le jeu), puis le casse VRAIMENT
     *  (ServerPlayerGameMode.destroyBlock) et compte les objets lâchés. Comparé à la main nue. */
    public static LiteralArgumentBuilder<CommandSourceStack> commande() {
        return Commands.literal("zenalite")
                .then(Commands.literal("essai").then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .then(Commands.argument("objet", ResourceLocationArgument.id())
                                .executes(c -> essai(c.getSource(), BlockPosArgument.getLoadedBlockPos(c, "pos"),
                                        ResourceLocationArgument.getId(c, "objet"))))));
    }

    private static int essai(CommandSourceStack src, BlockPos pos, ResourceLocation id) {
        ServerLevel level = src.getLevel();
        Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        Block bloc = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath("hazennstuff", "zenalite_deepslate_ore")).orElse(null);
        if (item == null || bloc == null) {
            src.sendFailure(Component.literal("objet inconnu ou Hazen 'n Stuff absent : " + id));
            return 0;
        }
        BlockState state = bloc.defaultBlockState();
        level.setBlock(pos, state, 3);
        FakePlayer faux = FakePlayerFactory.getMinecraft(level);
        ItemStack avant = faux.getMainHandItem();
        try {
            faux.moveTo(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 0, 90);
            faux.setOnGround(true);
            faux.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            float main = state.getDestroyProgress(faux, level, pos);
            faux.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
            boolean recolte = state.canHarvestBlock(level, pos, faux);
            float prog = state.getDestroyProgress(faux, level, pos);
            AABB zone = new AABB(pos).inflate(2);
            int objetsAvant = compter(level, zone);
            boolean casse = faux.gameMode.destroyBlock(pos);
            int lache = compter(level, zone) - objetsAvant;
            String txt = id + " : récolte " + (recolte ? "OUI" : "NON") + ", cassage " + secondes(prog) + " (main nue " + secondes(main)
                    + "), cassé " + casse + ", objets lâchés " + lache + ", bloc après : " + BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock());
            SurviePotes.LOG.info("[zenalite essai] {}", txt);
            src.sendSuccess(() -> Component.literal(txt), false);
            return recolte ? 1 : 0;
        } finally {
            faux.setItemInHand(InteractionHand.MAIN_HAND, avant);
        }
    }

    private static int compter(ServerLevel level, AABB zone) {
        int n = 0;
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, zone)) n += e.getItem().getCount();
        return n;
    }

    /** progression par tick → « 12,4 s (248 ticks) » (le jeu casse quand la somme atteint 1). */
    private static String secondes(float prog) {
        if (prog <= 0) return "impossible";
        int ticks = (int) Math.ceil(1.0 / prog);
        return String.format(java.util.Locale.FRANCE, "%.1f s (%d ticks)", ticks / 20.0, ticks);
    }

    private PiochesZenalite() {}
}
