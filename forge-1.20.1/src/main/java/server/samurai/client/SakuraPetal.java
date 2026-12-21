package server.samurai.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;

final class SakuraPetal extends TextureSheetParticle {
    private final float spin;
    private final float phase;

    SakuraPetal(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z);
        xd = vx;
        yd = vy;
        zd = vz;
        friction = .94f;
        gravity = .10f;
        hasPhysics = false;
        quadSize = (.052f + random.nextFloat() * .038f) * .70f;
        lifetime = 15 + random.nextInt(7);
        roll = oRoll = random.nextFloat() * (float) (2 * Math.PI);
        spin = (random.nextFloat() - .5f) * .46f;
        phase = roll;
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        xd += Math.sin(phase + age * .42) * .003;
        super.tick();
        oRoll = roll;
        roll += spin;
        alpha = net.minecraft.util.Mth.clamp((lifetime - age) / 8f, 0f, 1f);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
