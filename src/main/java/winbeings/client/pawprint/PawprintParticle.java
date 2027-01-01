package winbeings.client.pawprint;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import winbeings.client.firstperson.FirstPersonLogic;

/**
 * 爪印粒子：扁平 3.2×4 像素面片，始终水平贴地，朝向由生成时传入的身体朝向决定；
 * 存活 3 秒（60 tick），最后 1 秒线性渐隐消失。
 * 生成时通过速度参数传递朝向（xSpeed，度）、体型缩放（ySpeed）与生成者实体 id（zSpeed）。
 */
public final class PawprintParticle extends Particle {
    private static final float WIDTH_PIXELS = 3.2F;
    private static final float LENGTH_PIXELS = 4.0F;
    private static final int LIFETIME_TICKS = 60;
    private static final int FADE_TICKS = 20;

    private final int ownerId;
    private final float yawRad;
    private final float halfWidth;
    private final float halfLength;
    private final float u0;
    private final float u1;
    private final float v0;
    private final float v1;

    private PawprintParticle(ClientLevel level, double x, double y, double z,
                             float yawDegrees, float scale, int ownerId, TextureAtlasSprite sprite) {
        super(level, x, y, z);
        this.setPos(x, y, z);
        this.xo = x;
        this.yo = y;
        this.zo = z;
        this.ownerId = ownerId;
        this.yawRad = yawDegrees * Mth.DEG_TO_RAD;
        this.halfWidth = WIDTH_PIXELS / 16.0F * scale * 0.5F;
        this.halfLength = halfLength(scale);
        this.u0 = sprite.getU0();
        this.u1 = sprite.getU1();
        this.v0 = sprite.getV0();
        this.v1 = sprite.getV1();
        this.lifetime = LIFETIME_TICKS;
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.friction = 1.0F;
        this.xd = 0.0D;
        this.yd = 0.0D;
        this.zd = 0.0D;
        this.rCol = 1.0F;
        this.gCol = 1.0F;
        this.bCol = 1.0F;
        this.alpha = 1.0F;
    }

    public static ParticleProvider<SimpleParticleType> provider(SpriteSet spriteSet) {
        return (type, level, x, y, z, xSpeed, ySpeed, zSpeed) ->
                new PawprintParticle(level, x, y, z, (float) xSpeed, (float) ySpeed, (int) zSpeed, spriteSet.get(level.random));
    }

    /** 指定体型缩放下的爪印半长（沿朝向方向，单位：格）。 */
    public static float halfLength(float scale) {
        return LENGTH_PIXELS / 16.0F * scale * 0.5F;
    }

    /** 是否处于“真实第一人称渲染本地玩家自身”的视角，且该爪印由本地玩家自己生成。 */
    private boolean shouldFollowFirstPersonBody() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer localPlayer = mc.player;
        return localPlayer != null
                && this.ownerId == localPlayer.getId()
                && mc.options.getCameraType() == CameraType.FIRST_PERSON
                && mc.getCameraEntity() == localPlayer
                && FirstPersonLogic.getInstance().shouldApplyThirdPerson(false);
    }

    @Override
    public void tick() {
        super.tick();
        int remaining = this.lifetime - this.age;
        this.alpha = remaining <= 0 ? 0.0F : (remaining < FADE_TICKS ? remaining / (float) FADE_TICKS : 1.0F);
    }

    @Override
    public void render(VertexConsumer consumer, Camera camera, float partialTick) {
        Vec3 cameraPos = camera.getPosition();
        float px = (float) (Mth.lerp(partialTick, this.xo, this.x) - cameraPos.x);
        float py = (float) (Mth.lerp(partialTick, this.yo, this.y) - cameraPos.y);
        float pz = (float) (Mth.lerp(partialTick, this.zo, this.z) - cameraPos.z);
        // 真实第一人称渲染本地玩家时，FPM 会把玩家身体按 FirstPersonLogic 偏移后移；
        // 仅对本地玩家自己生成的爪印施加同一偏移，使爪印与偏移后的身体对齐（其他视角/玩家不偏移）
        if (shouldFollowFirstPersonBody()) {
            Vec3 offset = FirstPersonLogic.getInstance().getOffset();
            px += (float) offset.x;
            py += (float) offset.y;
            pz += (float) offset.z;
        }
        // 贴地水平面片：局部 +Z（纹理上方）对齐玩家身体朝向，宽度沿局部 X
        float forwardX = -Mth.sin(this.yawRad);
        float forwardZ = Mth.cos(this.yawRad);
        float rightX = -forwardZ;
        float rightZ = forwardX;
        float fwdX = forwardX * this.halfLength;
        float fwdZ = forwardZ * this.halfLength;
        float rgtX = rightX * this.halfWidth;
        float rgtZ = rightZ * this.halfWidth;
        int light = this.getLightColor(partialTick);
        // 从上方看逆时针顺序，法线朝上
        vertex(consumer, px + fwdX - rgtX, py, pz + fwdZ - rgtZ, this.u0, this.v0, light);
        vertex(consumer, px - fwdX - rgtX, py, pz - fwdZ - rgtZ, this.u0, this.v1, light);
        vertex(consumer, px - fwdX + rgtX, py, pz - fwdZ + rgtZ, this.u1, this.v1, light);
        vertex(consumer, px + fwdX + rgtX, py, pz + fwdZ + rgtZ, this.u1, this.v0, light);
    }

    private void vertex(VertexConsumer consumer, float x, float y, float z, float u, float v, int light) {
        consumer.addVertex(x, y, z)
                .setUv(u, v)
                .setColor(this.rCol, this.gCol, this.bCol, this.alpha)
                .setLight(light)
                .setNormal(0.0F, 1.0F, 0.0F);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
