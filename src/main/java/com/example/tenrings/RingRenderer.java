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
        for (int i = 0; i < 10; i++) {
            float a = time * 0.08F + i * (float) Math.PI / 5;
            pose.pushPose();
            pose.translate(Math.cos(a) * 1.4, 1.0 + Math.sin(time * 0.1F + i) * 0.15, Math.sin(a) * 1.4);
            pose.mulPose(Axis.YP.rotation((float) Math.PI / 2 - a));
            pose.scale(0.6F, 0.6F, 0.6F);
            Minecraft.getInstance().getItemRenderer().renderStatic(ring, ItemDisplayContext.NONE,
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose,
                    event.getMultiBufferSource(), player.level(), i);
            pose.popPose();
        }
    }
}
