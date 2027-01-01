package winbeings.client.fox;

import org.joml.Vector3f;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import winbeings.WinBeings;
import winbeings.appearance.AppearanceData;
import winbeings.appearance.AppearanceService;
import winbeings.clawthorn.ClawthornService;
import winbeings.client.clawthorn.ClawTipsModel;
import winbeings.client.clawthorn.ClawthornLayer;
import winbeings.client.collar.CollarRenderer;
import winbeings.client.firstperson.FirstPersonLogic;
import winbeings.client.firstperson.FirstPersonManager;
import winbeings.client.pawprint.PawprintSpawner;
import winbeings.race.RaceService;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * 狐族玩家外观渲染（移植自 Murmol 兽形渲染管线，仅保留狐形态）。
 */
@EventBusSubscriber(modid = WinBeings.MODID, value = Dist.CLIENT)
public final class FoxFormRenderer {
    private static final float TAIL_BLEND_TICKS = 4.0F;
    private static final ResourceLocation FOX_TEXTURE = ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "textures/entities/fox.png");
    /**
     * 颜色叠加层（透明底）：瞳孔/虹膜/肉垫为白色蒙版；主要/次要/第三颜色为细节贴图
     * （每像素 = 原始蒙版颜色 / 该层基准色，保留蒙版自身的明度与饱和度基值，再乘玩家所选颜色）。
     */
    private static final String FOX_FORM_TEXTURE_DIR = "textures/entities/form/fox/";
    private static final ResourceLocation FOX_LAYER_PRIMARY = ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, FOX_FORM_TEXTURE_DIR + "fox_layer_color_first.png");
    private static final ResourceLocation FOX_LAYER_SECONDARY = ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, FOX_FORM_TEXTURE_DIR + "fox_layer_color_second.png");
    private static final ResourceLocation FOX_LAYER_THIRD = ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, FOX_FORM_TEXTURE_DIR + "fox_layer_color_third.png");
    private static final ResourceLocation FOX_LAYER_PUPIL = ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, FOX_FORM_TEXTURE_DIR + "fox_layer_eye_insight.png");
    private static final ResourceLocation FOX_LAYER_IRIS = ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, FOX_FORM_TEXTURE_DIR + "fox_layer_eye_outsight.png");
    private static final ResourceLocation FOX_LAYER_PAW_PADS = ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, FOX_FORM_TEXTURE_DIR + "fox_layer_paw.png");
    /** 叠加层相对基础模型的轻微放大，避免同位置面片 z-fighting */
    private static final float OVERLAY_SCALE = 1.002F;
    private static final WeakHashMap<Player, TailBlend> TAIL_BLENDS = new WeakHashMap<>();
    /** 乘黄形态在 Murmol 中调用 enableFirstPersonArm()：不显示第一人称手臂 */
    private static final boolean SHOW_FIRST_PERSON_ARM = false;

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        if (!RaceService.isFoxForm(player)) {
            return;
        }
        PlayerModel bodyModel = FoxFormModels.getBodyModel();
        if (bodyModel == null) {
            return;
        }
        hideVanillaParts(event.getRenderer().getModel());
        renderHumanoid(event, bodyModel);
    }

    private static void hideVanillaParts(PlayerModel model) {
        model.head.visible = false;
        model.hat.visible = false;
        model.body.visible = false;
        model.jacket.visible = false;
        model.leftArm.visible = false;
        model.leftLeg.visible = false;
        model.leftPants.visible = false;
        model.leftSleeve.visible = false;
        model.rightArm.visible = false;
        model.rightLeg.visible = false;
        model.rightPants.visible = false;
        model.rightSleeve.visible = false;
    }

    @SubscribeEvent
    public static void onRenderArm(RenderArmEvent event) {
        Player player = event.getPlayer();
        if (!RaceService.isFoxForm(player)) {
            return;
        }
        if (!SHOW_FIRST_PERSON_ARM) {
            // 不显示形态手臂时，同时隐藏原版玩家第一人称手臂；关闭“渲染前腿”时回退到原版手臂
            if (FirstPersonLogic.getInstance().shouldUseFirstPersonBody()) {
                event.setCanceled(true);
            }
            return;
        }
        PlayerModel bodyModel = FoxFormModels.getBodyModel();
        if (bodyModel == null) {
            return;
        }
        event.setCanceled(true);

        PlayerModel playerOriginal = (PlayerModel) ((net.minecraft.client.renderer.entity.player.PlayerRenderer) (Object) Minecraft.getInstance()
                .getEntityRenderDispatcher().getRenderer(player)).getModel();
        boolean lefthanded = event.getArm() == HumanoidArm.LEFT;
        ModelPart part = lefthanded ? bodyModel.leftArm : bodyModel.rightArm;
        boolean partVisible = part.visible;
        part.resetPose();
        if (lefthanded) {
            playerOriginal.leftArm.resetPose();
        } else {
            playerOriginal.rightArm.resetPose();
        }
        part.copyFrom(lefthanded ? playerOriginal.leftArm : playerOriginal.rightArm);
        part.visible = true;
        // 隐藏手臂上的物品挂点骨骼（left_item/right_item），避免第一人称出现多余面片
        for (String name : new String[] {"left_item", "right_item"}) {
            ModelPart itemBone = FoxBedrockPlayerAnimator.findBone(part, name);
            if (itemBone != null) {
                itemBone.visible = false;
            }
        }
        part.zRot = 0.1f;
        part.xRot = -0.005f;
        part.y = 2;
        // 第一人称专属手臂动画：右臂 Y 旋转 +45°，左臂 Y 旋转 -45°
        float armYaw = (float) Math.toRadians(45.0);
        if (lefthanded) {
            part.yRot -= armYaw;
        } else {
            part.yRot += armYaw;
        }
        part.render(event.getPoseStack(),
                event.getMultiBufferSource().getBuffer(RenderType.armorCutoutNoCull(FOX_TEXTURE)),
                event.getPackedLight(), LivingEntityRenderer.getOverlayCoords(player, 0));
        part.visible = partVisible;
    }

    private static void offsetScale(PlayerModel model, Vector3f offset) {
        model.head.offsetScale(offset);
        model.head.y += offset.x() > 0 ? 0.05 : -0.05;
        model.body.offsetScale(offset);
        model.leftArm.offsetScale(offset);
        model.rightArm.offsetScale(offset);
        model.leftLeg.offsetScale(offset);
        model.rightLeg.offsetScale(offset);
        model.hat.offsetScale(offset);
        model.hat.y += offset.x() > 0 ? 0.05 : -0.05;
        model.jacket.offsetScale(offset);
        model.leftSleeve.offsetScale(offset);
        model.rightSleeve.offsetScale(offset);
        model.leftPants.offsetScale(offset);
        model.rightPants.offsetScale(offset);
    }

    /** 按外观数据渲染颜色叠加层：主要、次要、第三颜色、瞳孔、虹膜、肉垫。 */
    private static void renderAppearanceLayers(PlayerModel model, PoseStack poseStack, MultiBufferSource buffer,
                                               int packedLight, int packedOverlayCoords, Player player) {
        AppearanceData appearance = AppearanceService.getAppearance(player);
        renderTintLayer(model, poseStack, buffer, packedLight, packedOverlayCoords, FOX_LAYER_PRIMARY, appearance.primary());
        renderTintLayer(model, poseStack, buffer, packedLight, packedOverlayCoords, FOX_LAYER_SECONDARY, appearance.secondary());
        renderTintLayer(model, poseStack, buffer, packedLight, packedOverlayCoords, FOX_LAYER_THIRD, appearance.third());
        renderTintLayer(model, poseStack, buffer, packedLight, packedOverlayCoords, FOX_LAYER_PUPIL, appearance.pupil());
        renderTintLayer(model, poseStack, buffer, packedLight, packedOverlayCoords, FOX_LAYER_IRIS, appearance.iris());
        renderTintLayer(model, poseStack, buffer, packedLight, packedOverlayCoords, FOX_LAYER_PAW_PADS, appearance.pawPads());
    }

    private static void renderTintLayer(PlayerModel model, PoseStack poseStack, MultiBufferSource buffer,
                                        int packedLight, int packedOverlayCoords, ResourceLocation texture, int rgb) {
        poseStack.pushPose();
        poseStack.scale(OVERLAY_SCALE, OVERLAY_SCALE, OVERLAY_SCALE);
        VertexConsumer consumer = buffer.getBuffer(RenderType.armorCutoutNoCull(texture));
        model.renderToBuffer(poseStack, consumer, packedLight, packedOverlayCoords, 0xFF000000 | (rgb & 0xFFFFFF));
        poseStack.popPose();
    }

    /** 是否处于「第一人称观看本地玩家自身」的视角（不要求 FPM 正在渲染，tick 阶段用）。 */
    public static boolean isFirstPersonLocalView(AbstractClientPlayer entity) {
        Minecraft mc = Minecraft.getInstance();
        return entity == mc.player
                && mc.options.getCameraType() == CameraType.FIRST_PERSON
                && entity == mc.getCameraEntity();
    }

    /**
     * 是否为「内置第一人称系统正在渲染本地玩家自身身体」。
     * 第三人称看自己 / 其他玩家均不满足；背包界面、述灵界面预览等 renderEntityInInventory
     * 自绘玩家模型路径不在第一人称渲染窗口内，正常显示头部。
     */
    public static boolean isFirstPersonLocalPlayer(AbstractClientPlayer entity) {
        return isFirstPersonLocalView(entity) && FirstPersonManager.isRenderingPlayer();
    }

    private static void renderHumanoid(RenderPlayerEvent event, PlayerModel model) {
        PoseStack poseStack = event.getPoseStack();
        ((HumanoidModel) event.getRenderer().getModel()).copyPropertiesTo(model);
        hideItemBones(model);
        AbstractClientPlayer entity = (AbstractClientPlayer) event.getEntity();
        float partialTick = event.getPartialTick();
        model.attackTime = entity.getAttackAnim(partialTick);
        float limbSwing = entity.walkAnimation.position(partialTick);
        float limbSwingAmount = entity.walkAnimation.speed(partialTick);
        float ageInTicks = entity.tickCount + partialTick;
        float interpolatedBodyYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        float interpolatedHeadYaw = Mth.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot);
        if (entity.isPassenger() && entity.getVehicle() instanceof LivingEntity vehicle) {
            interpolatedBodyYaw = Mth.rotLerp(partialTick, vehicle.yBodyRotO, vehicle.yBodyRot);
            float yawDiff = Mth.wrapDegrees(interpolatedHeadYaw - interpolatedBodyYaw);
            if (yawDiff < -85.0F) {
                yawDiff = -85.0F;
            }
            if (yawDiff >= 85.0F) {
                yawDiff = 85.0F;
            }
            interpolatedBodyYaw = interpolatedHeadYaw - yawDiff;
            if (yawDiff * yawDiff > 2500.0F) {
                interpolatedBodyYaw += yawDiff * 0.2F;
            }
            interpolatedBodyYaw = Mth.wrapDegrees(interpolatedBodyYaw);
        }
        float headPitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        float netHeadYaw = interpolatedHeadYaw - interpolatedBodyYaw;
        poseStack.pushPose();
        model.prepareMobModel(entity, limbSwing, limbSwingAmount, partialTick);
        model.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        applyTailAnimation(entity, model, limbSwing, limbSwingAmount, ageInTicks);
        // 灵力兽形贴地行走：四脚 Pad 块落地时在落点留下爪印
        PawprintSpawner.onPlayerRender(entity, model, partialTick, interpolatedBodyYaw);
        if (entity.hasPose(Pose.SLEEPING)) {
            Direction direction = entity.getBedOrientation();
            if (direction != null) {
                float eyeHeightOffset = entity.getEyeHeight(Pose.STANDING) - 0.1F;
                poseStack.translate(-direction.getStepX() * eyeHeightOffset, 0.0F, -direction.getStepZ() * eyeHeightOffset);
            }
        }
        float bodyScale = entity.getScale();
        poseStack.scale(bodyScale, bodyScale, bodyScale);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - interpolatedBodyYaw));
        FoxBedrockPlayerAnimator.applyBodyRenderTransform(entity, poseStack, ageInTicks);
        poseStack.scale(-0.938f, -0.938f, 0.938f);
        poseStack.translate(0.0D, -1.50D, 0.0D);
        Vector3f offset = new Vector3f(0.015f);
        offsetScale(model, offset);
        boolean firstPerson = isFirstPersonLocalPlayer(entity);
        ModelPart chestFur = firstPerson ? findChestFur(model.body) : null;
        if (firstPerson) {
            model.head.visible = false;
            if (chestFur != null) {
                chestFur.visible = false;
            }
        }
        VertexConsumer vertexConsumer = event.getMultiBufferSource().getBuffer(RenderType.armorCutoutNoCull(FOX_TEXTURE));
        int packedOverlayCoords = LivingEntityRenderer.getOverlayCoords(entity, 0);
        model.renderToBuffer(poseStack, vertexConsumer, event.getPackedLight(), packedOverlayCoords, -1);
        renderAppearanceLayers(model, poseStack, event.getMultiBufferSource(), event.getPackedLight(), packedOverlayCoords, entity);
        // 项圈：兽形同样挂在头部骨骼上（第一人称隐藏头部时跳过）
        if (!firstPerson && !entity.isSpectator() && !entity.isInvisible()) {
            CollarRenderer.renderOnHead(entity, model.head, poseStack, event.getMultiBufferSource(), event.getPackedLight());
        }
        // 兽形也渲染爪尖（不渲染肉垫）：沿兽形模型四肢当前姿态绘制
        if (ClawthornService.isActive(entity) && !entity.isSpectator() && !entity.isInvisible()) {
            renderFoxClaws(model, poseStack, event.getMultiBufferSource(), event.getPackedLight());
        }
        if (firstPerson) {
            model.head.visible = true;
            if (chestFur != null) {
                chestFur.visible = true;
            }
        }
        offset.negate();
        offsetScale(model, offset);
        poseStack.popPose();
    }

    /** 在兽形模型（乘黄）四肢上渲染爪棘果式爪尖：前肢为手、后肢为足并应用兽形后爪偏移。 */
    private static void renderFoxClaws(PlayerModel model, PoseStack ps, MultiBufferSource buf, int light) {
        ModelPart[] limbs = {model.leftArm, model.rightArm, model.leftLeg, model.rightLeg};
        boolean slim = ClawthornLayer.isSlimArm(limbs[0]);
        for (int i = 0; i < limbs.length; i++) {
            ClawTipsModel.renderLimb(limbs[i], i, slim, true, ps, buf, light);
        }
    }

    /** 第一人称（FPM）下隐藏胸前毛发块，避免遮挡镜头；模型导出时该块可能被 Blockbench 自动加后缀。 */
    private static ModelPart findChestFur(ModelPart body) {
        for (String name : new String[] {"chestfur", "chestfur_r1"}) {
            if (body.hasChild(name)) {
                return body.getChild(name);
            }
        }
        return null;
    }

    private static void hideItemBones(PlayerModel model) {
        for (ModelPart arm : new ModelPart[] {model.leftArm, model.rightArm}) {
            for (String name : new String[] {"left_item", "right_item"}) {
                ModelPart part = FoxBedrockPlayerAnimator.findBone(arm, name);
                if (part != null) {
                    part.visible = false;
                }
            }
        }
    }

    private static void applyTailAnimation(Player entity, PlayerModel model, float limbSwing, float limbSwingAmount, float ageInTicks) {
        FoxBedrockPlayerAnimator.BedrockAnimation idle = FoxBedrockPlayerAnimator.animationOf("tail_idle");
        FoxBedrockPlayerAnimator.BedrockAnimation walk = FoxBedrockPlayerAnimator.animationOf("tail_walk");
        if (idle == null && walk == null) {
            return;
        }
        Set<String> boneNames = new HashSet<>();
        if (idle != null) {
            boneNames.addAll(FoxBedrockPlayerAnimator.boneNames(idle));
        }
        if (walk != null) {
            boneNames.addAll(FoxBedrockPlayerAnimator.boneNames(walk));
        }
        Map<String, ModelPart> parts = new HashMap<>();
        for (String boneName : boneNames) {
            ModelPart part = FoxBedrockPlayerAnimator.findBone(model.body, boneName);
            if (part != null) {
                parts.put(boneName, part);
            }
        }
        if (parts.isEmpty()) {
            return;
        }
        parts.values().forEach(part -> part.getAllParts().forEach(ModelPart::resetPose));

        boolean targetWalking = limbSwingAmount > 0.01F;
        TailBlend blend = TAIL_BLENDS.computeIfAbsent(entity, ignored -> new TailBlend());
        if (blend.walking != targetWalking) {
            blend.walking = targetWalking;
            blend.blendStartAge = ageInTicks;
        }
        float walkPhase = limbSwing * 0.03331F;
        if (targetWalking) {
            blend.walkPhase = walkPhase;
        }
        float progress = Mth.clamp((ageInTicks - blend.blendStartAge) / TAIL_BLEND_TICKS, 0.0F, 1.0F);
        float walkWeight = blend.walking ? progress : 1.0F - progress;

        float idleTime = idle == null ? 0.0F : FoxBedrockPlayerAnimator.animationTime(idle, ageInTicks / 20.0F);
        float walkTime = walk == null ? 0.0F : FoxBedrockPlayerAnimator.animationTime(walk, blend.walkPhase);
        for (String boneName : boneNames) {
            ModelPart part = parts.get(boneName);
            if (part == null) {
                continue;
            }
            float x = 0.0F;
            float y = 0.0F;
            float z = 0.0F;
            if (idle != null && walkWeight < 1.0F) {
                float[] rotation = FoxBedrockPlayerAnimator.sampleExtraRotation(idle, boneName, idleTime);
                if (rotation != null) {
                    x += rotation[0] * (1.0F - walkWeight);
                    y += rotation[1] * (1.0F - walkWeight);
                    z += rotation[2] * (1.0F - walkWeight);
                }
            }
            if (walk != null && walkWeight > 0.0F) {
                float[] rotation = FoxBedrockPlayerAnimator.sampleExtraRotation(walk, boneName, walkTime);
                if (rotation != null) {
                    x += rotation[0] * limbSwingAmount * walkWeight;
                    y += rotation[1] * limbSwingAmount * walkWeight;
                    z += rotation[2] * limbSwingAmount * walkWeight;
                }
            }
            part.xRot += (float) Math.toRadians(x);
            part.yRot += (float) Math.toRadians(y);
            part.zRot += (float) Math.toRadians(z);
        }
    }

    private static final class TailBlend {
        boolean walking;
        float blendStartAge = Float.NEGATIVE_INFINITY;
        float walkPhase;
    }

    private FoxFormRenderer() {
    }
}
