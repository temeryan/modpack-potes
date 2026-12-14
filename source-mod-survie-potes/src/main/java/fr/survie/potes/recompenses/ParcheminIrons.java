package fr.survie.potes.recompenses;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import fr.survie.potes.SurviePotes;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.registries.ItemRegistry;
import java.util.Collection;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/**
 * Récompense « parchemin d'Iron's au hasard » des quêtes « Gros boss » (créateur 2026-12-14), donnée par une récompense
 * « commande » de FTB Quests : /survie_potes recompense parchemin {p} rare|epic.
 * Classe chargée SEULEMENT si Iron's Spells est installé.
 * Tirage (PROPOSÉ) : rareté d'abord — « rare » : Rare 75 %, Épique 20 %, Légendaire 5 % ; « epic » : Épique 75 %, Légendaire 25 % —
 * puis un sort au hasard (même chance pour chacun) parmi les sorts activés, trouvables en butin (comme le butin d'Iron's),
 * qui atteignent cette rareté ; niveau = le plus bas niveau du sort qui a cette rareté.
 */
public final class ParcheminIrons {
    private ParcheminIrons() {}

    /** Essai sans joueur : /survie_potes recompense essai_parchemin rare|epic <n> → n tirages écrits dans le log. */
    public static LiteralArgumentBuilder<CommandSourceStack> essai() {
        return Commands.literal("essai_parchemin").then(Commands.argument("rarete_min", StringArgumentType.word())
                .then(Commands.argument("n", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 1000)).executes(c -> {
                    String min = StringArgumentType.getString(c, "rarete_min");
                    int n = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "n");
                    java.util.Map<String, Integer> parRarete = new java.util.TreeMap<>();
                    RandomSource r = RandomSource.create();
                    for (int i = 0; i < n; i++) {
                        ItemStack p = parchemin(min, r);
                        var sc = ISpellContainer.get(p);
                        String rar = sc == null || sc.getSpellAtIndex(0) == null ? "vide" : String.valueOf(sc.getSpellAtIndex(0).getRarity());
                        parRarete.merge(rar, 1, Integer::sum);
                    }
                    var tous = SpellRegistry.getEnabledSpells();
                    SurviePotes.LOG.info("[récompenses essai] {} parchemins « {} » : {} (sorts activés {}, dont trouvables en butin {}, rareté max ≥ rare {}, rareté min ≤ rare {})",
                            n, min, parRarete, tous.size(), tous.stream().filter(AbstractSpell::allowLooting).count(),
                            tous.stream().filter(s -> s.getRarity(s.getMaxLevel()).getValue() >= 2).count(),
                            tous.stream().filter(s -> s.getRarity(s.getMinLevel()).getValue() <= 2).count());
                    c.getSource().sendSuccess(() -> Component.literal(parRarete.toString()), false);
                    return n;
                })));
    }

    public static LiteralArgumentBuilder<CommandSourceStack> commande() {
        return Commands.literal("parchemin").then(Commands.argument("joueurs", EntityArgument.players())
                .then(Commands.argument("rarete_min", StringArgumentType.word())
                        .suggests((c, b) -> { b.suggest("rare"); b.suggest("epic"); return b.buildFuture(); })
                        .executes(c -> donner(c.getSource(), EntityArgument.getPlayers(c, "joueurs"), StringArgumentType.getString(c, "rarete_min")))));
    }

    static SpellRarity tirerRarete(String min, RandomSource r) {
        float x = r.nextFloat();
        if ("epic".equals(min)) return x < 0.75f ? SpellRarity.EPIC : SpellRarity.LEGENDARY;
        return x < 0.75f ? SpellRarity.RARE : x < 0.95f ? SpellRarity.EPIC : SpellRarity.LEGENDARY;
    }

    private static int donner(CommandSourceStack src, Collection<ServerPlayer> joueurs, String min) {
        if (!"rare".equals(min) && !"epic".equals(min)) {
            src.sendFailure(Component.literal("rarete_min : rare ou epic"));
            return 0;
        }
        int n = 0;
        for (ServerPlayer j : joueurs) {
            ItemStack p = parchemin(min, j.getRandom());
            if (p.isEmpty()) {
                SurviePotes.LOG.error("[récompenses] aucun sort trouvable de rareté {} ou plus : rien donné à {}", min, j.getGameProfile().getName());
                continue;
            }
            Recompenses.donner(j, p);
            n++;
        }
        return n;
    }

    static ItemStack parchemin(String min, RandomSource r) {
        SpellRarity rarete = tirerRarete(min, r);
        for (int essai = 0; essai < 3; essai++) {
            SpellRarity voulue = rarete;
            List<AbstractSpell> sorts = SpellRegistry.getEnabledSpells().stream()
                    .filter(s -> s != SpellRegistry.none() && s.allowLooting() && s.getRarity(s.getMaxLevel()).getValue() >= voulue.getValue()
                            && s.getRarity(s.getMinLevel()).getValue() <= voulue.getValue())
                    .toList();
            if (!sorts.isEmpty()) {
                AbstractSpell s = sorts.get(r.nextInt(sorts.size()));
                int niveau = Math.max(s.getMinLevel(), Math.min(s.getMaxLevel(), s.getMinLevelForRarity(voulue)));
                // getMinLevelForRarity arrondit parfois un niveau trop haut : redescendre tant que la rareté reste celle voulue
                while (niveau > s.getMinLevel() && s.getRarity(niveau - 1).getValue() >= voulue.getValue()) niveau--;
                while (niveau < s.getMaxLevel() && s.getRarity(niveau).getValue() < voulue.getValue()) niveau++;
                ItemStack p = new ItemStack(ItemRegistry.SCROLL.get());
                ISpellContainer.createScrollContainer(s, niveau, p);
                SurviePotes.LOG.info("[récompenses] parchemin {} niv. {} ({} ; voulu {}, {} sorts possibles)", s.getSpellId(), niveau,
                        s.getRarity(niveau), voulue, sorts.size());
                return p;
            }
            // aucune : rareté juste au-dessus (sinon en dessous)
            rarete = voulue == SpellRarity.LEGENDARY ? SpellRarity.EPIC : SpellRarity.values()[voulue.ordinal() + 1];
        }
        return ItemStack.EMPTY;
    }
}
