package fr.survie.potes.zenalite;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fr.survie.potes.Reglages;
import fr.survie.potes.SurviePotes;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Modificateur de butin global « survie_potes:zenalite_sans_forge » (data/survie_potes/loot_modifiers/zenalite_sans_forge.json) :
 * la table de butin d'un minerai de zénalite ne donne RIEN si l'outil du contexte n'est pas une des pioches du tag.
 * Pourquoi en plus de BlockDropsEvent : Create (BlockHelper.destroyBlockAs : foreuses, scies, déployeurs…) lance bien
 * BlockDropsEvent mais lâche quand même SA liste (Block.getDrops) même si l'événement est annulé (seule l'expérience est
 * coupée ; vu dans le bytecode de Create 6.0.10 et sur le serveur de test). Tout ce qui passe par la table de butin du bloc
 * (Create, autres mods, explosions si elles cassaient le bloc) a l'outil dans le contexte (vide pour une machine sans outil).
 * Déployeur de Create tenant une Forge = outil Forge = autorisé.
 */
public final class ButinZenalite extends LootModifier {
    public static final MapCodec<ButinZenalite> CODEC = RecordCodecBuilder.mapCodec(i -> codecStart(i).apply(i, ButinZenalite::new));
    private static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, SurviePotes.MODID);
    static {
        TYPES.register("zenalite_sans_forge", () -> CODEC);
    }

    public ButinZenalite(LootItemCondition[] conditions) {
        super(conditions);
    }

    public static void brancher(IEventBus bus) {
        TYPES.register(bus);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext ctx) {
        BlockState state = ctx.getParamOrNull(LootContextParams.BLOCK_STATE);
        if (state == null || !Reglages.ZENALITE_PIOCHES.get() || !state.is(PiochesZenalite.MINERAIS)) return loot;
        ItemStack outil = ctx.getParamOrNull(LootContextParams.TOOL);
        if (outil != null && outil.is(PiochesZenalite.PIOCHES)) return loot;
        return new ObjectArrayList<>();
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
