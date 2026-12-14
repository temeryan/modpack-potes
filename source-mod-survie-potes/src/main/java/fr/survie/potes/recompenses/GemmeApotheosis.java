package fr.survie.potes.recompenses;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.shadowsoffire.apotheosis.socket.gem.Gem;
import dev.shadowsoffire.apotheosis.socket.gem.GemRegistry;
import dev.shadowsoffire.apotheosis.socket.gem.Purity;
import dev.shadowsoffire.apotheosis.tiers.GenContext;
import dev.shadowsoffire.apotheosis.tiers.WorldTier;
import fr.survie.potes.SurviePotes;
import java.util.Arrays;
import java.util.Collection;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Récompense « gemme d'Apotheosis au hasard » des quêtes « Gros boss » (créateur 2026-12-14), donnée par une récompense
 * « commande » de FTB Quests : /survie_potes recompense gemme {p} <palier du monde> <pureté>.
 * Classe chargée SEULEMENT si Apotheosis est installé.
 * Gemme tirée comme le butin d'Apotheosis (poids des gemmes au palier du monde donné, contraintes de dimension = dimension
 * du joueur), pureté FIXE donnée (relevée au minimum de la gemme si elle en a un) : PROPOSÉ palier 4 → ascent + flawed
 * (Imparfaite), palier 5 → pinnacle + normal (Normale).
 */
public final class GemmeApotheosis {
    private GemmeApotheosis() {}

    public static LiteralArgumentBuilder<CommandSourceStack> commande() {
        return Commands.literal("gemme").then(Commands.argument("joueurs", EntityArgument.players())
                .then(Commands.argument("palier", StringArgumentType.word())
                        .suggests((c, b) -> { for (WorldTier t : WorldTier.values()) b.suggest(t.getSerializedName()); return b.buildFuture(); })
                        .then(Commands.argument("purete", StringArgumentType.word())
                                .suggests((c, b) -> { for (Purity p : Purity.values()) b.suggest(p.getSerializedName()); return b.buildFuture(); })
                                .executes(c -> donner(c.getSource(), EntityArgument.getPlayers(c, "joueurs"),
                                        StringArgumentType.getString(c, "palier"), StringArgumentType.getString(c, "purete"))))));
    }

    /** Essai sans joueur : /survie_potes recompense essai_gemme <palier> <pureté> <n> → n tirages (joueur factice au point d'apparition). */
    public static LiteralArgumentBuilder<CommandSourceStack> essai() {
        return Commands.literal("essai_gemme").then(Commands.argument("palier", StringArgumentType.word())
                .then(Commands.argument("purete", StringArgumentType.word())
                        .then(Commands.argument("n", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 1000)).executes(c -> {
                            ServerLevel sl = c.getSource().getServer().overworld();
                            ServerPlayer fp = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(sl);
                            fp.setPos(sl.getSharedSpawnPos().getCenter());
                            int n = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "n");
                            java.util.Map<String, Integer> m = new java.util.TreeMap<>();
                            for (int i = 0; i < n; i++) {
                                ItemStack s = gemme(fp, StringArgumentType.getString(c, "palier"), StringArgumentType.getString(c, "purete"));
                                m.merge(s == null ? "rien" : s.getHoverName().getString(), 1, Integer::sum);
                            }
                            SurviePotes.LOG.info("[récompenses essai] {} gemmes : {}", n, m);
                            c.getSource().sendSuccess(() -> Component.literal(m.size() + " gemmes différentes (log)"), false);
                            return n;
                        }))));
    }

    static ItemStack gemme(ServerPlayer j, String palier, String purete) {
        WorldTier tier = Arrays.stream(WorldTier.values()).filter(t -> t.getSerializedName().equals(palier)).findFirst().orElse(null);
        Purity pur = Arrays.stream(Purity.values()).filter(p -> p.getSerializedName().equals(purete)).findFirst().orElse(null);
        if (tier == null || pur == null) return null;
        GenContext ctx = GenContext.standalone(j.getRandom(), tier, j.getLuck(), (ServerLevel) j.level(), j.blockPosition());
        Gem g = GemRegistry.INSTANCE.getRandomItem(ctx);
        if (g == null) return null;
        return g.toStack(Purity.max(pur, g.getMinPurity()));
    }

    private static int donner(CommandSourceStack src, Collection<ServerPlayer> joueurs, String palier, String purete) {
        WorldTier tier = Arrays.stream(WorldTier.values()).filter(t -> t.getSerializedName().equals(palier)).findFirst().orElse(null);
        Purity pur = Arrays.stream(Purity.values()).filter(p -> p.getSerializedName().equals(purete)).findFirst().orElse(null);
        if (tier == null || pur == null) {
            src.sendFailure(Component.literal("palier (haven…pinnacle) ou pureté (cracked…perfect) inconnu"));
            return 0;
        }
        int n = 0;
        for (ServerPlayer j : joueurs) {
            GenContext ctx = GenContext.standalone(j.getRandom(), tier, j.getLuck(), (ServerLevel) j.level(), j.blockPosition());
            Gem g = GemRegistry.INSTANCE.getRandomItem(ctx);
            if (g == null) {
                SurviePotes.LOG.error("[récompenses] aucune gemme possible (palier {}, {}) : rien donné à {}", palier, j.level().dimension().location(),
                        j.getGameProfile().getName());
                continue;
            }
            Purity p = Purity.max(pur, g.getMinPurity());
            ItemStack s = g.toStack(p);
            SurviePotes.LOG.info("[récompenses] gemme {} ({}) pour {}", g.getId(), p.getSerializedName(), j.getGameProfile().getName());
            Recompenses.donner(j, s);
            n++;
        }
        return n;
    }
}
