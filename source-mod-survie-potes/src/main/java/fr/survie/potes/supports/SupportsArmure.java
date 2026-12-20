package fr.survie.potes.supports;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Supports d'armure (créateur 2026-12-20) :
 * - tous ont des bras, même ceux d'avant (Quark ne les donne qu'aux supports posés après lui) ;
 * - Maj + clic droit : on échange TOUT son équipement avec celui du support : 4 pièces d'armure, main droite (sceptre…),
 *   et main gauche du support ↔ notre GRIMOIRE d'Iron's (emplacement Curios) s'il y en a un en jeu, sinon notre main gauche ;
 * - clic droit avec un objet sur le BRAS GAUCHE du support : l'objet va dans sa main gauche (main vide : on la reprend).
 */
public final class SupportsArmure {
    private static final EquipmentSlot[] ARMURE = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final boolean GRIMOIRE = ModList.get().isLoaded("curios") && ModList.get().isLoaded("irons_spellbooks");

    public static void brancher() {
        NeoForge.EVENT_BUS.addListener(SupportsArmure::bras);
        NeoForge.EVENT_BUS.addListener(SupportsArmure::clic);
    }

    private static void bras(EntityJoinLevelEvent e) {
        if (!e.getLevel().isClientSide && e.getEntity() instanceof ArmorStand s && !s.isMarker() && !s.isShowArms()) s.setShowArms(true);
    }

    private static void clic(PlayerInteractEvent.EntityInteractSpecific e) {
        if (!(e.getTarget() instanceof ArmorStand s) || s.isMarker() || e.getHand() != InteractionHand.MAIN_HAND) return;
        Player p = e.getEntity();
        if (p.isSpectator()) return;
        if (p.isShiftKeyDown()) {
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));
            if (!e.getLevel().isClientSide) echanger(p, s);
            return;
        }
        if (brasGauche(s, e.getLocalPos())) {
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));
            if (!e.getLevel().isClientSide) {
                ItemStack tenu = p.getMainHandItem(), sienne = s.getItemBySlot(EquipmentSlot.OFFHAND);
                if (tenu.isEmpty() && sienne.isEmpty()) return;
                s.setItemSlot(EquipmentSlot.OFFHAND, tenu.copy());
                p.setItemInHand(InteractionHand.MAIN_HAND, sienne);
                son(s);
            }
        }
    }

    /** Le clic touche-t-il le bras gauche du support ? (sa gauche à lui ; bras = hauteur des épaules aux mains) */
    private static boolean brasGauche(ArmorStand s, Vec3 local) {
        double k = s.isSmall() ? 0.5 : 1.0;
        if (local.y < 0.55 * k || local.y > 1.45 * k) return false;
        double a = Math.toRadians(s.getYRot());
        double gauche = local.x * Math.cos(a) + local.z * Math.sin(a);       // composante vers sa gauche
        return gauche > 0.17 * k;
    }

    private static void echanger(Player p, ArmorStand s) {
        boolean echange = false;
        for (EquipmentSlot sl : ARMURE) {
            ItemStack moi = p.getItemBySlot(sl), lui = s.getItemBySlot(sl);
            if (moi.isEmpty() && lui.isEmpty()) continue;
            if (!p.isCreative() && EnchantmentHelper.has(moi, net.minecraft.world.item.enchantment.EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE)) continue;  // malédiction du lien
            p.setItemSlot(sl, lui); s.setItemSlot(sl, moi); echange = true;
        }
        ItemStack moiMain = p.getMainHandItem(), luiMain = s.getItemBySlot(EquipmentSlot.MAINHAND);
        if (!moiMain.isEmpty() || !luiMain.isEmpty()) { p.setItemInHand(InteractionHand.MAIN_HAND, luiMain); s.setItemSlot(EquipmentSlot.MAINHAND, moiMain); echange = true; }
        ItemStack luiGauche = s.getItemBySlot(EquipmentSlot.OFFHAND);
        boolean viaGrimoire = false;
        if (GRIMOIRE) {
            ItemStack livre = Grimoire.lire(p);
            if (Grimoire.estGrimoire(luiGauche) || (luiGauche.isEmpty() && !livre.isEmpty())) {
                if (Grimoire.ecrire(p, luiGauche)) { s.setItemSlot(EquipmentSlot.OFFHAND, livre); viaGrimoire = true; echange = true; }
            }
        }
        if (!viaGrimoire) {
            ItemStack moiGauche = p.getOffhandItem();
            if (!moiGauche.isEmpty() || !luiGauche.isEmpty()) { p.setItemInHand(InteractionHand.OFF_HAND, luiGauche); s.setItemSlot(EquipmentSlot.OFFHAND, moiGauche); echange = true; }
        }
        if (echange) { son(s); p.swing(InteractionHand.MAIN_HAND, true); }
    }

    private static void son(ArmorStand s) {
        s.level().playSound(null, s.getX(), s.getY(), s.getZ(), SoundEvents.ARMOR_EQUIP_GENERIC.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private SupportsArmure() {}
}
