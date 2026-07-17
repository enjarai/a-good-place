package nl.enjarai.a_good_place.particles;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nl.enjarai.a_good_place.AGoodPlace;
import nl.enjarai.a_good_place.pack.AnimationParameters;
import nl.enjarai.a_good_place.pack.AnimationsManager;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

// static class so we have 1 less method call for get instance as isHidden will be called a lot
public class BlocksParticlesManager {

    protected static final Map<BlockPos, PlacingBlockParticle> PARTICLES = new HashMap<>();
    //replace each time so its thread safe. Supposedly faster than a concurrent set
    private static final Set<BlockPos> HIDDEN_BLOCKS = new CopyOnWriteArraySet<>();


    public static void addParticle(BlockState state, BlockPos pos, ClientLevel level, Direction face, Player player, InteractionHand hand) {
        AnimationParameters param = AnimationsManager.getAnimation(state, pos, level);

        if (param != null) {
            Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();

            if (camera.position().distanceToSqr(Vec3.atCenterOf(pos)) <= 1024.0) {
                var p = new ConfiguredPlacingParticle(level, pos, face, player, hand, param);

                var old = PARTICLES.put(pos, p);
                if (old != null) {
                    old.remove();
                }

                //dont hide stuff with tile renderer (hiding will make tile renderer disappear too)
                boolean isJustModel = state.getRenderShape() == RenderShape.MODEL;

                if (isJustModel) {
                    p.canRender = true;
                    hideBlock(pos);
                } else {
                    p.canRender = false;
                }

                // add to particle engine for ticking only (NO_RENDER group handles no rendering)
                Minecraft.getInstance().particleEngine.add(p);
            }
        }
    }

    public static void hideBlock(BlockPos pos) {
        HIDDEN_BLOCKS.add(pos);
    }

    public static boolean isBlockHidden(BlockPos pos) {
        return HIDDEN_BLOCKS.contains(pos);
    }

    public static void unHideBlock(BlockPos pos) {
        boolean success = HIDDEN_BLOCKS.remove(pos);
        if (success) {
            markBlockForRender(pos);
        }
    }

    private static void markBlockForRender(BlockPos pos) {
        ClientLevel level = Minecraft.getInstance().level;
        BlockState state = level.getBlockState(pos);
        //this just calls set block dirty which calls set section dirty for neighbors
        level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
    }


    //tick manually just to be safe (only used when not added to particle engine)
    public static void tickParticles(ClientLevel level) {
        if (AGoodPlace.RENDER_AS_VANILLA_PARTICLES) return;

        var iterator = PARTICLES.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            var p = entry.getValue();
            p.tick();
            if (!p.isAlive()) iterator.remove();
        }
    }

    public static void submitParticles(PoseStack poseStack, SubmitNodeCollector collector, float partialTick) {
        if (PARTICLES.isEmpty()) return;

        var cameraPos = Minecraft.getInstance().gameRenderer.mainCamera().position();
        for (var p : PARTICLES.values()) {
            p.submitBlock(poseStack, cameraPos, collector, partialTick);
        }
    }

    public static void modifyTilePosition(BlockPos pos, PoseStack pose, float partialTicks) {
        // we are on render thread here so we can just check if we are rendering particles
        var particle = PARTICLES.get(pos);
        if (particle != null) {
            particle.applyAnimation(pose, partialTicks);
        }
    }


    public static void clear() {
        PARTICLES.clear();
        HIDDEN_BLOCKS.clear();
    }
}
