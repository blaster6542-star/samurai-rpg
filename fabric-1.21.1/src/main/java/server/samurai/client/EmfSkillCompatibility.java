package server.samurai.client;

import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.core.util.Vec3f;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import traben.entity_model_features.EMFAnimationApi;
import traben.entity_model_features.models.parts.EMFModelPartRoot;

/** Restores the parts controlled by the playing Samurai skill. */
public final class EmfSkillCompatibility extends EMFAnimationApi.EMFAnimationHook {
    private static final List<String> OWNED_PARTS = List.of(
            "body", "jacket", "head", "hat", "right_arm", "right_sleeve", "left_arm", "left_sleeve");
    private static final List<String> FOCUS_LEGS = List.of("right_leg", "right_pants", "left_leg", "left_pants");
    private final Map<EMFModelPartRoot, List<Pose>> pending = new IdentityHashMap<>();

    static void register() throws Exception {
        EMFAnimationApi.registerAnimationHook(new EmfSkillCompatibility());
    }

    @Override
    public boolean onAnimationStart(AnimationContext context, boolean cancelled) {
        var root = context.animatingModelRoot();
        pending.remove(root);
        if (cancelled || !(EMFAnimationApi.getCurrentEntity() instanceof AbstractClientPlayer player)) return true;
        var layer = PlayerAnimationAccess.getPlayerAnimLayer(player);
        if (layer.get3DTransform("skillActive", TransformType.POSITION, 0, Vec3f.ZERO).getX() <= .5f) return true;
        var parts = root.getAllVanillaPartsByNameEMF();
        var poses = new ArrayList<Pose>();
        snapshot(parts, OWNED_PARTS, poses);
        if (layer.get3DTransform("focusMotion", TransformType.POSITION, 0, Vec3f.ZERO).getX() > 0)
            snapshot(parts, FOCUS_LEGS, poses);
        if (!poses.isEmpty()) pending.put(root, poses);
        return true;
    }

    private static void snapshot(Map<String, ? extends ModelPart> parts, List<String> names, List<Pose> poses) {
        for (String name : names) {
            ModelPart part = parts.get(name);
            if (part != null) poses.add(new Pose(part));
        }
    }

    @Override
    public void onAnimationEnd(AnimationContext context, boolean cancelled) {
        // EMF also calls this after an animation error. Nothing persists into the next cast,
        // player, resource reload, or world; other mods' pause registrations are untouched.
        var poses = pending.remove(context.animatingModelRoot());
        if (poses != null) poses.forEach(Pose::restore);
    }

    private record Pose(ModelPart part, float x, float y, float z,
                        float rx, float ry, float rz, float sx, float sy, float sz) {
        Pose(ModelPart part) {
            this(part, part.x, part.y, part.z, part.xRot, part.yRot, part.zRot,
                    part.xScale, part.yScale, part.zScale);
        }
        void restore() {
            part.x = x; part.y = y; part.z = z;
            part.xRot = rx; part.yRot = ry; part.zRot = rz;
            part.xScale = sx; part.yScale = sy; part.zScale = sz;
        }
    }
}
