package fr.survie.potes.runes.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/**
 * Symbole d'une rune originelle qui flotte un instant (zone d'un sort runique) : apparaît, « respire » (lumière qui monte puis
 * redescend) et disparaît en montant doucement. Couleur = école du sort (passée dans la vitesse de la particule : r, g, b).
 */
public class ParticuleRune extends TextureSheetParticle {
    private final float rC, gC, bC;

    ParticuleRune(ClientLevel lvl, double x, double y, double z, double r, double g, double b, SpriteSet sprites) {
        super(lvl, x, y, z, 0, 0, 0);
        rC = (float) r; gC = (float) g; bC = (float) b;
        xd = 0; yd = 0.008 + random.nextFloat() * 0.006; zd = 0;
        lifetime = 50 + random.nextInt(50);
        quadSize = 0.22F + random.nextFloat() * 0.18F;
        hasPhysics = false;
        gravity = 0;
        pickSprite(sprites);
        majCouleur();
    }

    private void majCouleur() {
        float vie = Mth.sin((float) Math.PI * age / lifetime);                 // apparaît puis disparaît
        float souffle = 0.8F + 0.2F * Mth.sin(age * 0.3F);                     // petite respiration pendant sa vie
        alpha = Mth.clamp(vie * souffle, 0, 1);
        float k = 0.85F + 0.15F * souffle;
        setColor(rC * k, gC * k, bC * k);
    }

    @Override
    public void tick() {
        super.tick();
        majCouleur();
    }

    @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }
    @Override protected int getLightColor(float pt) { return 0xF000F0; }

    public record Fabrique(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType t, ClientLevel lvl, double x, double y, double z, double r, double g, double b) {
            return new ParticuleRune(lvl, x, y, z, r, g, b, sprites);
        }
    }
}
