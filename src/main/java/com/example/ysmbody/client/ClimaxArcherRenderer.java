package com.example.ysmbody.client;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.entity.ClimaxArcherEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.SkeletonModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.SkeletonRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

public class ClimaxArcherRenderer extends SkeletonRenderer<ClimaxArcherEntity> {
    private static final ResourceLocation TEX_TIER_1 =
            ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "textures/entity/climax_archer/climax_archer_1.png");
    private static final ResourceLocation TEX_TIER_2 =
            ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "textures/entity/climax_archer/climax_archer_2.png");
    private static final ResourceLocation CLOTHES_TIER_1 =
            ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "textures/entity/climax_archer/climax_archer_clothes_1.png");
    private static final ResourceLocation CLOTHES_TIER_2 =
            ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "textures/entity/climax_archer/climax_archer_clothes_2.png");

    public ClimaxArcherRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.addLayer(new ClimaxArcherClothingLayer(this, context.getModelSet()));
    }

    @Override
    public ResourceLocation getTextureLocation(ClimaxArcherEntity entity) {
        return entity.getClimaxTier() >= 2 ? TEX_TIER_2 : TEX_TIER_1;
    }

    private static final class ClimaxArcherClothingLayer extends RenderLayer<ClimaxArcherEntity, SkeletonModel<ClimaxArcherEntity>> {
        private final SkeletonModel<ClimaxArcherEntity> layerModel;

        private ClimaxArcherClothingLayer(RenderLayerParent<ClimaxArcherEntity, SkeletonModel<ClimaxArcherEntity>> parent, EntityModelSet modelSet) {
            super(parent);
            this.layerModel = new SkeletonModel<>(modelSet.bakeLayer(ModelLayers.STRAY_OUTER_LAYER));
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                           ClimaxArcherEntity entity, float limbSwing, float limbSwingAmount,
                           float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
            if (entity.isInvisible()) return;
            ResourceLocation clothTex = entity.getClimaxTier() >= 2 ? CLOTHES_TIER_2 : CLOTHES_TIER_1;
            this.getParentModel().copyPropertiesTo(this.layerModel);
            this.layerModel.prepareMobModel(entity, limbSwing, limbSwingAmount, partialTicks);
            this.layerModel.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(clothTex));
            this.layerModel.renderToBuffer(poseStack, vc, packedLight, LivingEntityRenderer.getOverlayCoords(entity, 0.0F));
        }
    }
}
