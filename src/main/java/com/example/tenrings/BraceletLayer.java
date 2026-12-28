package com.example.tenrings;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

public class BraceletLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public BraceletLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light, AbstractClientPlayer player,
                       float a, float b, float c, float d, float e, float f) {
        ItemStack held = player.getMainHandItem().is(TenRings.RINGS.get()) ? player.getMainHandItem() : player.getOffhandItem();
        if (!held.is(TenRings.RINGS.get()) || player.isInvisible()) return;
        int mode = held.getOrCreateTag().getInt("mode");
        if (mode == 2 || mode == 4) return;
        arm(pose, buffer, player, getParentModel().rightArm, -0.0625);
        arm(pose, buffer, player, getParentModel().leftArm, 0.0625);
    }

    private void arm(PoseStack pose, MultiBufferSource buffer, AbstractClientPlayer player, ModelPart part, double x) {
        ItemStack ring = new ItemStack(TenRings.BRACELET.get());
        pose.pushPose();
        part.translateAndRotate(pose);
        for (int i = 0; i < 5; i++) {
            pose.pushPose();
            pose.translate(x, (3.5 + i * 1.4) / 16.0, 0);
            pose.scale(0.42F, 0.42F, 0.42F);
            Minecraft.getInstance().getItemRenderer().renderStatic(ring, ItemDisplayContext.NONE,
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, buffer, player.level(), i);
            pose.popPose();
        }
        pose.popPose();
    }

    @Mod.EventBusSubscriber(modid = "tenrings", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class Register {
        @SubscribeEvent
        public static void addLayers(EntityRenderersEvent.AddLayers event) {
            for (String skin : event.getSkins()) {
                PlayerRenderer renderer = event.getSkin(skin);
                if (renderer != null) renderer.addLayer(new BraceletLayer(renderer));
            }
        }
    }
}
