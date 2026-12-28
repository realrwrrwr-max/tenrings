package com.example.tenrings;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "tenrings", value = Dist.CLIENT)
public class RingRenderer {
    @SubscribeEvent
    public static void onRender(RenderPlayerEvent.Post event) {
        Player player = event.getEntity();
        if (!player.getMainHandItem().is(TenRings.RINGS.get()) && !player.getOffhandItem().is(TenRings.RINGS.get())) return;
        PoseStack pose = event.getPoseStack();
        ItemStack ring = new ItemStack(TenRings.GOLD_RING.get());
        float time = player.tickCount + event.getPartialTick();
        ItemStack held = player.getMainHandItem().is(TenRings.RINGS.get()) ? player.getMainHandItem() : player.getOffhandItem();
        int mode = held.getOrCreateTag().getInt("mode");
        if (mode != 2 && mode != 4) return;
        float body = (float) Math.toRadians(player.yBodyRot);
        for (int i = 0; i < 10; i++) {
            float a = time * (mode == 2 ? 0.25F : 0.08F) + i * (float) Math.PI / 5;
            pose.pushPose();
            if (mode == 4) {
                double side = Math.cos(i * Math.PI / 9) * 1.6;
                double up = 1.1 + Math.sin(i * Math.PI / 9) * 1.4;
                pose.translate(Math.cos(body) * side + Math.sin(body) * 0.7, up, Math.sin(body) * side - Math.cos(body) * 0.7);
                pose.mulPose(Axis.YP.rotation(-body));
            } else {
                double tilt = mode == 2 ? (i % 2 == 0 ? 0.6 : -0.6) : 0;
                pose.translate(Math.cos(a) * 1.4, 1.0 + Math.sin(a) * tilt + Math.sin(time * 0.1F + i) * 0.15, Math.sin(a) * 1.4);
                pose.mulPose(Axis.YP.rotation((float) Math.PI / 2 - a));
            }
            pose.mulPose(Axis.ZP.rotation(time * 0.1F));
            pose.scale(0.6F, 0.6F, 0.6F);
            Minecraft.getInstance().getItemRenderer().renderStatic(ring, ItemDisplayContext.NONE,
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose,
                    event.getMultiBufferSource(), player.level(), i);
            pose.popPose();
        }
    }
}
