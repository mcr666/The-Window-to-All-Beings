package winbeings.client.collar;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

import winbeings.WinBeings;

/**
 * 项圈模型（Blockbench 导出，64×64 贴图）。
 * band / buckle 始终渲染；lock（含子组 jewelry）仅在有绑定诅咒时渲染。
 */
public class CollarModel extends EntityModel<Entity> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(WinBeings.MODID, "collar"), "main");

    private final ModelPart band;
    private final ModelPart buckle;
    private final ModelPart lock;

    public CollarModel(ModelPart root) {
        this.band = root.getChild("band");
        this.buckle = root.getChild("buckle");
        this.lock = root.getChild("lock");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        partdefinition.addOrReplaceChild("band", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5.0F, -2.0F, -5.0F, 10.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(24, 0).addBox(-5.0F, -2.0F, 4.0F, 10.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 6).addBox(4.0F, -2.0F, -4.0F, 1.0F, 2.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(20, 6).addBox(-5.0F, -2.0F, -4.0F, 1.0F, 2.0F, 8.0F, new CubeDeformation(0.0F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        PartDefinition buckle = partdefinition.addOrReplaceChild("buckle", CubeListBuilder.create()
                .texOffs(0, 34).addBox(-2.0F, -3.0F, -6.0F, 4.0F, 2.0F, 2.0F, new CubeDeformation(-0.6F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        buckle.addOrReplaceChild("buckle_r1", CubeListBuilder.create()
                .texOffs(0, 38).mirror().addBox(-2.0F, -1.0F, -1.0F, 4.0F, 2.0F, 2.0F, new CubeDeformation(-0.61F)).mirror(false),
                PartPose.offsetAndRotation(-1.4F, -1.0F, -5.0F, 0.0F, 0.0F, -1.5708F));

        buckle.addOrReplaceChild("buckle_r2", CubeListBuilder.create()
                .texOffs(0, 38).addBox(-2.0F, -1.0F, -1.0F, 4.0F, 2.0F, 2.0F, new CubeDeformation(-0.61F)),
                PartPose.offsetAndRotation(1.4F, -1.0F, -5.0F, 0.0F, 0.0F, 1.5708F));

        buckle.addOrReplaceChild("buckle_r3", CubeListBuilder.create()
                .texOffs(0, 34).addBox(-2.0F, -1.0F, -1.0F, 4.0F, 2.0F, 2.0F, new CubeDeformation(-0.6F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, 0.0F, 0.0F, -3.1416F));

        PartDefinition lock = partdefinition.addOrReplaceChild("lock", CubeListBuilder.create(),
                PartPose.offset(1.4F, -1.0F, -5.0F));

        lock.addOrReplaceChild("lockin_r1", CubeListBuilder.create()
                .texOffs(1, 42).addBox(-1.0F, -1.0F, -1.0F, 4.0F, 2.0F, 2.0F, new CubeDeformation(-0.7F)),
                PartPose.offsetAndRotation(-1.4F, -0.4F, 0.0F, 0.0F, 0.0F, 1.5708F));

        PartDefinition jewelry = lock.addOrReplaceChild("jewelry", CubeListBuilder.create(),
                PartPose.offset(-2.1F, 3.4F, 0.5F));

        jewelry.addOrReplaceChild("cube_r1", CubeListBuilder.create()
                .texOffs(2, 18).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.7071F, -0.75F, -0.5F, 0.0F, 0.0F, 0.7854F));

        jewelry.addOrReplaceChild("cube_r2", CubeListBuilder.create()
                .texOffs(1, 18).addBox(-1.0F, -1.0F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.19F)),
                PartPose.offsetAndRotation(0.7071F, -0.7071F, -0.5F, 0.0F, 0.0F, 0.7854F));

        return LayerDefinition.create(meshdefinition, 64, 64);
    }

    /** 渲染项圈带与扣具（不受诅咒影响）。 */
    public void renderBase(PoseStack poseStack, VertexConsumer consumer, int light, int overlay) {
        band.render(poseStack, consumer, light, overlay, -1);
        buckle.render(poseStack, consumer, light, overlay, -1);
    }

    /** 渲染锁扣与宝石（贴图颜色）。 */
    public void renderLock(PoseStack poseStack, VertexConsumer consumer, int light, int overlay) {
        lock.render(poseStack, consumer, light, overlay, -1);
    }

    @Override
    public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer consumer, int light, int overlay, int rgb) {
        renderBase(poseStack, consumer, light, overlay);
        renderLock(poseStack, consumer, light, overlay);
    }
}
