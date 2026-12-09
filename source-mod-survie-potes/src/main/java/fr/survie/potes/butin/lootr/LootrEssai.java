package fr.survie.potes.butin.lootr;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import fr.survie.potes.Reglages;
import fr.survie.potes.SurviePotes;
import fr.survie.potes.butin.ButinPartage;
import fr.survie.potes.butin.ReductionButin;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import noobanidus.mods.lootr.common.api.LootrAPI;
import noobanidus.mods.lootr.common.api.data.ILootrInfoProvider;
import noobanidus.mods.lootr.common.api.data.blockentity.ILootrBlockEntity;

/**
 * /survie_potes butin essai &lt;x y z&gt; [tirages] (op niveau 2) : tire la table de butin du conteneur Lootr
 * à cette position comme le ferait Lootr, puis applique la règle pour les rangs 0 à 4, et écrit le total
 * des objets ciblés avant/après (dans le chat et le log). Ne touche pas aux inventaires réels du coffre.
 */
public final class LootrEssai {
    private LootrEssai() {}

    public static LiteralArgumentBuilder<CommandSourceStack> commande() {
        return Commands.literal("essai")
                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(c -> essai(c.getSource(), BlockPosArgument.getLoadedBlockPos(c, "pos"), 200))
                        .then(Commands.argument("tirages", IntegerArgumentType.integer(1, 5000))
                                .executes(c -> essai(c.getSource(), BlockPosArgument.getLoadedBlockPos(c, "pos"),
                                        IntegerArgumentType.getInteger(c, "tirages")))));
    }

    private static void dire(CommandSourceStack src, String txt) {
        src.sendSuccess(() -> Component.literal(txt), false);
        SurviePotes.LOG.info("[essai butin] {}", txt);
    }

    private static int essai(CommandSourceStack src, BlockPos pos, int tirages) {
        ServerLevel level = src.getLevel();
        BlockEntity be = level.getBlockEntity(pos);
        ILootrBlockEntity lootr = be == null ? null : LootrAPI.resolveBlockEntity(be);
        if (!(lootr instanceof ILootrInfoProvider provider)) {
            dire(src, "Pas de conteneur Lootr en " + pos.toShortString() + " (" + (be == null ? "rien" : be.getType()) + ")");
            return 0;
        }
        ResourceKey<LootTable> cle = provider.getInfoLootTable();
        if (cle == null) { dire(src, "Conteneur Lootr sans table de butin en " + pos.toShortString()); return 0; }
        LootTable table = level.getServer().reloadableRegistries().getLootTable(cle);
        FakePlayer faux = FakePlayerFactory.getMinecraft(level);
        int nbOuvreurs = provider.getActualOpeners() == null ? 0 : provider.getActualOpeners().size();
        dire(src, "Conteneur " + (provider.getInfoNewType() == null ? "?" : provider.getInfoNewType().getName()) + " en " + pos.toShortString() + ", table " + cle.location()
                + ", ouvreurs réels : " + nbOuvreurs + ", " + tirages + " tirages par rang, % = " + Reglages.POURCENTAGES.get());
        for (int rang = 0; rang <= 4; rang++) {
            int pct = ReductionButin.pourcentagePourRang(rang, Reglages.POURCENTAGES.get());
            long avantCible = 0, apresCible = 0, autres = 0, autresApres = 0, affAvant = 0, affApres = 0;
            for (int k = 0; k < tirages; k++) {
                SimpleContainer inv = new SimpleContainer(provider.getInfoContainerSize());
                LootParams params = new LootParams.Builder(level)
                        .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                        .withParameter(LootContextParams.THIS_ENTITY, faux)
                        .create(LootContextParamSets.CHEST);
                table.fill(inv, params, level.random.nextLong());
                long[] av = compter(inv);
                ButinPartage.reduire(inv, rang == 0 ? 100 : pct, level.random);
                long[] ap = compter(inv);
                avantCible += av[0]; apresCible += ap[0]; autres += av[1]; autresApres += ap[1]; affAvant += av[2]; affApres += ap[2];
            }
            double ratio = avantCible == 0 ? 0 : 100.0 * apresCible / avantCible;
            dire(src, String.format("rang %d (%d %%) : objets ciblés %d → %d (%.1f %%) dont à affixes %d → %d, autres objets %d → %d",
                    rang, rang == 0 ? 100 : pct, avantCible, apresCible, ratio, affAvant, affApres, autres, autresApres));
        }
        return 1;
    }

    /** [objets ciblés, autres objets, objets à affixes Apotheosis] (en nombre d'objets, pas de piles). */
    private static long[] compter(SimpleContainer inv) {
        long c = 0, a = 0, x = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            var s = inv.getItem(i);
            if (s.isEmpty()) continue;
            if (ButinPartage.estCible(s)) c += s.getCount(); else a += s.getCount();
            if (ButinPartage.aAffixesApotheosis(s)) x += s.getCount();
        }
        return new long[] {c, a, x};
    }
}
