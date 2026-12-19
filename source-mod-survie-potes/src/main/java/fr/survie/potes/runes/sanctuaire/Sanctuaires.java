package fr.survie.potes.runes.sanctuaire;

import fr.survie.potes.magie.MagieIrons;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.network.SyncManaPacket;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Zones du Sanctuaire céleste (côté serveur). Règles (créateur 2026-12-19) :
 * rayon = 10 blocs × puissance sacrée (la puissance de sort générale ne compte pas), hauteur = 2 × rayon, sans plafond ;
 * entretien = 10 mana/s + 2,5 par bloc de rayon au-delà de 10 (35/s à 200 %), régénération NORMALE (si elle suffit, on tient) ;
 * TOUS les joueurs dans le cercle volent (créateur 2026-12-20), comme en créatif à 50 % de la vitesse ; le lanceur paie
 * +7 mana/s par AUTRE joueur présent dans le cercle ; fin : relancer le sort, mana insuffisant, mort, déconnexion,
 * changement de dimension, ou lanceur à plus de 16 blocs hors du cercle ; en sortant on reçoit 5 s de chute lente ; recharge 20 s.
 */
public final class Sanctuaires {
    public static final int COULEUR_SACREE = 0xFFE196;
    public static final float PAR_INVITE = 7.0F;   // mana/s par autre joueur dans le cercle
    private static final float VITESSE_VOL = 0.025F, VITESSE_NORMALE = 0.05F;
    private static final String MARQUE_VOL = "survie_potes_vol_sanctuaire";

    private static final class Zone {
        final int id; final UUID lanceur; final ResourceKey<Level> dim; final Vec3 c; final float rayon, hauteur;
        Zone(int id, UUID lanceur, ResourceKey<Level> dim, Vec3 c, float rayon) { this.id = id; this.lanceur = lanceur; this.dim = dim; this.c = c; this.rayon = rayon; this.hauteur = 2 * rayon; }
        SanctuaireData.Zone donnees() { return new SanctuaireData.Zone(id, c.x, c.y, c.z, rayon, hauteur, COULEUR_SACREE); }
    }

    private static final Map<UUID, Zone> ZONES = new HashMap<>();
    private static int prochainId = 1;

    public static void brancher() {
        NeoForge.EVENT_BUS.addListener(Sanctuaires::tick);
        NeoForge.EVENT_BUS.addListener(Sanctuaires::connexion);
        NeoForge.EVENT_BUS.addListener(Sanctuaires::deconnexion);
        NeoForge.EVENT_BUS.addListener(Sanctuaires::dimension);
        NeoForge.EVENT_BUS.addListener(Sanctuaires::mort);
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent e) -> ZONES.clear());
    }

    public static float rayon(LivingEntity lanceur) {
        return (float) (10.0 * lanceur.getAttributeValue(AttributeRegistry.HOLY_SPELL_POWER));
    }

    public static float entretien(float rayon) {
        return Math.max(2.0F, 10.0F + 2.5F * (rayon - 10.0F));
    }

    public static boolean actif(Player p) { return ZONES.containsKey(p.getUUID()); }

    public static void ouvrir(ServerPlayer p, Vec3 centre) {
        fermer(p, false);
        Zone z = new Zone(prochainId++, p.getUUID(), p.level().dimension(), centre, rayon(p));
        ZONES.put(p.getUUID(), z);
        PacketDistributor.sendToPlayersInDimension(p.serverLevel(), new SanctuaireData.Ajout(z.donnees()));
        p.level().playSound(null, centre.x, centre.y, centre.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.4F);
    }

    /** Ferme la zone du joueur (s'il en a une) : retire le vol accordé, chute lente, recharge du sort. */
    public static void fermer(ServerPlayer p, boolean recharge) {
        Zone z = ZONES.remove(p.getUUID());
        if (z == null) return;
        MinecraftServer srv = p.getServer();
        if (srv != null) {
            var niveau = srv.getLevel(z.dim);
            if (niveau != null) {
                PacketDistributor.sendToPlayersInDimension(niveau, new SanctuaireData.Retrait(z.id));
                niveau.playSound(null, z.c.x, z.c.y, z.c.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 1.4F);
            }
        }
        retirerVol(p);
        if (recharge && MagieIrons.SORT_SANCTUAIRE != null) {
            MagicData md = MagicData.getPlayerMagicData(p);
            md.getPlayerCooldowns().addCooldown(MagieIrons.SORT_SANCTUAIRE.get(), 20 * 20);
            md.getPlayerCooldowns().syncToPlayer(p);
        }
    }

    private static void donnerVol(ServerPlayer p) {
        if (p.getPersistentData().getBoolean(MARQUE_VOL)) return;
        p.getAbilities().mayfly = true;
        p.getAbilities().setFlyingSpeed(VITESSE_VOL);
        p.onUpdateAbilities();
        p.getPersistentData().putBoolean(MARQUE_VOL, true);
    }

    private static void retirerVol(ServerPlayer p) {
        if (!p.getPersistentData().getBoolean(MARQUE_VOL)) return;
        p.getPersistentData().remove(MARQUE_VOL);
        p.getAbilities().setFlyingSpeed(VITESSE_NORMALE);
        if (!p.isCreative() && !p.isSpectator()) {
            boolean volait = p.getAbilities().flying;
            p.getAbilities().mayfly = false;
            p.getAbilities().flying = false;
            if (volait || !p.onGround()) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0, false, false, true));
        }
        p.onUpdateAbilities();
    }

    private static boolean dedans(Zone z, ServerPlayer j) {
        if (j.level().dimension() != z.dim) return false;
        double dx = j.getX() - z.c.x, dz = j.getZ() - z.c.z;
        return dx * dx + dz * dz <= z.rayon * z.rayon && j.getY() >= z.c.y - 2 && j.getY() <= z.c.y + z.hauteur;
    }

    private static void tick(ServerTickEvent.Post e) {
        MinecraftServer srv = e.getServer();
        boolean seconde = srv.getTickCount() % 20 == 0;
        java.util.Set<UUID> volent = new java.util.HashSet<>();
        java.util.List<ServerPlayer> aFermer = new java.util.ArrayList<>();
        Iterator<Map.Entry<UUID, Zone>> it = ZONES.entrySet().iterator();
        while (it.hasNext()) {
            Zone z = it.next().getValue();
            ServerPlayer p = srv.getPlayerList().getPlayer(z.lanceur);
            if (p == null) { it.remove(); continue; }
            if (p.level().dimension() != z.dim || !p.isAlive()) { aFermer.add(p); continue; }
            double dx = p.getX() - z.c.x, dz = p.getZ() - z.c.z;
            if (Math.sqrt(dx * dx + dz * dz) > z.rayon + 16) { p.displayClientMessage(Component.translatable("survie_potes.sanctuaire.trop_loin").withStyle(ChatFormatting.GOLD), true); aFermer.add(p); continue; }
            int invites = 0;
            for (ServerPlayer j : srv.getPlayerList().getPlayers()) {
                if (!dedans(z, j) || j.isSpectator()) continue;
                volent.add(j.getUUID());
                if (j != p && !j.isCreative()) invites++;
            }
            if (seconde && !p.isCreative()) {
                MagicData md = MagicData.getPlayerMagicData(p);
                float cout = entretien(z.rayon) + PAR_INVITE * invites;
                if (md.getMana() < cout) {
                    p.displayClientMessage(Component.translatable("survie_potes.sanctuaire.plus_de_mana").withStyle(ChatFormatting.GOLD), true);
                    aFermer.add(p);
                } else {
                    md.setMana(md.getMana() - cout);
                    PacketDistributor.sendToPlayer(p, new SyncManaPacket(md));
                }
            }
        }
        for (ServerPlayer p : aFermer) fermer(p, true);
        // vol : accordé à tout joueur dans un cercle encore ouvert, retiré (avec chute lente) à ceux qui en sont sortis
        for (ServerPlayer j : srv.getPlayerList().getPlayers()) {
            boolean dansUn = volent.contains(j.getUUID()) && ZONES.values().stream().anyMatch(z -> dedans(z, j));
            if (dansUn && !j.isCreative() && !j.isSpectator()) donnerVol(j); else retirerVol(j);
        }
    }

    private static void envoyerZones(ServerPlayer p) {
        PacketDistributor.sendToPlayer(p, new SanctuaireData.Retrait(-1));
        for (Zone z : ZONES.values()) if (z.dim == p.level().dimension()) PacketDistributor.sendToPlayer(p, new SanctuaireData.Ajout(z.donnees()));
    }

    private static void connexion(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        retirerVol(p);   // vol resté accordé (arrêt du serveur pendant un vol) : on le retire
        envoyerZones(p);
    }

    private static void deconnexion(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) { fermer(p, false); retirerVol(p); }
    }

    private static void dimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) { fermer(p, true); envoyerZones(p); }
    }

    private static void mort(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) fermer(p, true);
    }

    private Sanctuaires() {}
}
