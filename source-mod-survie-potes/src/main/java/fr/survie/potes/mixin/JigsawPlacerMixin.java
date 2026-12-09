package fr.survie.potes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import fr.survie.potes.villages.Plafonds;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Maisons du prêtre / du charpentier : X % des villages en ont une, au plus 1 par village (voir Plafonds). Quand l'assembleur de village (JigsawPlacement.Placer)
 * tire une pool pour accrocher un bâtiment, on retire ou on met en tête ces maisons selon le village (liste « pieces »).
 * WrapOperation (MixinExtras) : compatible avec d'autres mods qui toucheraient au même appel.
 */
@Mixin(targets = "net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement$Placer")
public abstract class JigsawPlacerMixin {
    @Shadow @Final private List<? super PoolElementStructurePiece> pieces;

    @WrapOperation(method = "tryPlacingChildren",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/levelgen/structure/pools/StructureTemplatePool;getShuffledTemplates(Lnet/minecraft/util/RandomSource;)Ljava/util/List;"))
    private List<StructurePoolElement> survie_potes$plafondParVillage(StructureTemplatePool pool, RandomSource random,
                                                                      Operation<List<StructurePoolElement>> original) {
        return Plafonds.filtrer(original.call(pool, random), this.pieces, random);
    }
}
