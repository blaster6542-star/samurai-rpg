package server.samurai.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.core.util.Vec3f;
import dev.kosmx.playerAnim.impl.IAnimatedPlayer;
import dev.kosmx.playerAnim.impl.animation.AnimationApplier;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.spell_engine.internals.casting.SpellCaster;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import server.samurai.Samurai;

/** Third-person pose assembly for the authored concentration and release tracks. */
public final class FocusPose {
    private static final ThreadLocal<Frame> CURRENT = new ThreadLocal<>();
    // Accessed on the render thread. Entries disappear with their client player.
    private static final Map<AbstractClientPlayer, State> STATES = new WeakHashMap<>();

    private FocusPose() {}

    public static void render(AbstractClientPlayer player, PlayerModel<?> model, float partial, Runnable render) {
        var animation = ((IAnimatedPlayer) player).playerAnimator_getAnimation();
        animation.setTickDelta(partial);
        float active = Mth.clamp(channel(animation, "focusMotion"), 0, 1);
        Item item = player.getMainHandItem().getItem();
        if (active <= 0 && !(item instanceof Samurai.Katana)) {
            render.run();
            return;
        }

        var state = STATES.computeIfAbsent(player, ignored -> new State());
        var frame = new Frame(player, model, animation, state, item, active, partial);
        Frame outer = CURRENT.get();
        CURRENT.set(frame);
        try {
            render.run();
            frame.rememberIdle();
        } finally {
            if (outer == null) CURRENT.remove();
            else CURRENT.set(outer);
        }
    }

    public static void beforePart(AnimationApplier animation, String bone, ModelPart part) {
        Frame frame = CURRENT.get();
        if (frame != null && frame.animation == animation && frame.active > 0) frame.beforePart(bone, part);
    }

    public static void afterPart(AnimationApplier animation, String bone, ModelPart part) {
        Frame frame = CURRENT.get();
        if (frame != null && frame.animation == animation && frame.active > 0) frame.afterPart(bone, part);
    }

    /** Blend the held item from the attachment recorded with the idle pose. */
    public static boolean attachEntryWeapon(AbstractClientPlayer player, PoseStack pose, Vec3f position, Vec3f rotation) {
        Frame frame = CURRENT.get();
        if (frame == null || frame.player != player || frame.entry >= 1 || frame.neutral == null) return false;
        var from = frame.neutral.weapon;
        float t = frame.entry;
        pose.translate(Mth.lerp(t, from.position.x, position.getX()) / 16,
                Mth.lerp(t, from.position.y, position.getY()) / 16,
                Mth.lerp(t, from.position.z, position.getZ()) / 16);
        pose.mulPose(new Quaternionf(from.rotation).slerp(rotation(rotation), t));
        return true;
    }

    private static float channel(AnimationApplier animation, String bone) {
        return animation.get3DTransform(bone, TransformType.POSITION, Vec3f.ZERO).getX();
    }

    private static Quaternionf rotation(Vec3f angles) {
        return new Quaternionf().rotationZYX(angles.getZ(), angles.getY(), angles.getX());
    }

    private static float ease(float value) {
        float t = Mth.clamp(value, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static Vector3f hips(PlayerModel<?> model) {
        return new Vector3f((model.leftLeg.x + model.rightLeg.x) / 2,
                (model.leftLeg.y + model.rightLeg.y) / 2, (model.leftLeg.z + model.rightLeg.z) / 2);
    }

    private static Vector3f waist(ModelPart torso) {
        return new Vector3f(0, 12 * torso.yScale, 0)
                .rotate(new Quaternionf().rotationZYX(torso.zRot, torso.yRot, torso.xRot))
                .add(torso.x, torso.y, torso.z);
    }

    private static void translate(ModelPart part, Vector3f offset) {
        part.setPos(part.x + offset.x, part.y + offset.y, part.z + offset.z);
    }

    private static final class State {
        private Neutral idle;
        private float castSpeed;
    }

    private static final class Frame {
        private final AbstractClientPlayer player;
        private final PlayerModel<?> model;
        private final AnimationApplier animation;
        private final State state;
        private final Item item;
        private final float active;
        private final float gait;
        private final float rootYaw;
        private final float entry;
        private final Neutral neutral;
        private Vector3f vanillaGap;
        private PartPose gaitLeg;

        private Frame(AbstractClientPlayer player, PlayerModel<?> model, AnimationApplier animation, State state,
                      Item item, float active, float partial) {
            this.player = player;
            this.model = model;
            this.animation = animation;
            this.state = state;
            this.item = item;
            this.active = active;
            var process = ((SpellCaster.Player) player).getSpellCastProcess();
            if (SamuraiAimPreview.owns(process)) state.castSpeed = process.spell().value().active.cast.movement_speed;
            float speed = state.castSpeed;
            if (speed <= 0 && active > 0) speed = channel(animation, "focusStride") / active;
            if (player.isCrouching()) speed *= Mth.clamp((float) player.getAttributeValue(Attributes.SNEAKING_SPEED), 0, 1);
            float motion = player.walkAnimation.speed(partial) / Math.max(.04f, speed);
            float clock = channel(animation, "skillClock");
            boolean release = channel(animation, "skillPhase") >= .5f;
            float attack = release ? ease(clock / .075f) * (1 - ease((clock - .20f) / .33f)) : 0;
            boolean grounded = player.onGround();
            // Issen's teleport briefly clears onGround even when the player lands on a solid block.
            if (!grounded && active > 0 && release && clock <= .10f
                    && Math.round(channel(animation, "skillKind")) == 6 && player.getDeltaMovement().y <= 0) {
                grounded = player.level().getBlockCollisions(player, player.getBoundingBox().move(0, -.125, 0))
                        .iterator().hasNext();
            }
            gait = grounded && !player.isPassenger() ? ease((motion - .06f) / .24f) * (1 - .78f * attack) : 1;
            rootYaw = animation.get3DTransform("body", TransformType.ROTATION, Vec3f.ZERO).getY();
            Neutral idle = state.idle;
            boolean matches = idle != null && idle.item == item && idle.crouching == player.isCrouching()
                    && player.tickCount - idle.tick <= 8 && player.getMainArm() == HumanoidArm.RIGHT;
            neutral = matches ? idle : null;
            entry = active > 0 && !release && matches ? ease(clock / .22f) : 1;
        }

        private void beforePart(String bone, ModelPart part) {
            gaitLeg = null;
            switch (bone) {
                case "head" -> vanillaGap = hips(model).sub(waist(model.body));
                case "leftLeg", "rightLeg" -> gaitLeg = new PartPose(part);
            }
        }

        private void afterPart(String bone, ModelPart part) {
            if (gaitLeg != null) {
                float defaultX = bone.equals("leftLeg") ? 1.9f : -1.9f;
                float dx = gaitLeg.x - defaultX;
                float dz = gaitLeg.z;
                float c = Mth.cos(rootYaw);
                float s = Mth.sin(rootYaw);
                // Remove the renderer's root turn from the vanilla stance offset.
                part.setPos(part.x + active * (c * dx + s * dz),
                        part.y + active * (gaitLeg.y - 12), part.z + active * (c * dz - s * dx));
                gaitLeg.blendFrom(part, gait);
            }
            if (!bone.equals("torso") || vanillaGap == null) return;
            // At this point both legs have their final poses. Put the upper rig
            // on the resulting pelvis, then fade back into vanilla's joint offset.
            var offset = hips(model).sub(waist(model.body)).fma(active - 1, vanillaGap);
            translate(model.body, offset);
            translate(model.head, offset);
            translate(model.hat, offset);
            translate(model.rightArm, offset);
            translate(model.leftArm, offset);
            if (entry < 1) neutral.blendInto(model, entry);
        }

        private void rememberIdle() {
            if (active > 0 || channel(animation, "skillActive") > 0 || player.getMainArm() != HumanoidArm.RIGHT
                    || !(item instanceof Samurai.Katana)) return;
            state.idle = new Neutral(model, item, player.isCrouching(), player.tickCount, Attachment.capture(animation));
            if (!SamuraiAimPreview.owns(((SpellCaster.Player) player).getSpellCastProcess())) state.castSpeed = 0;
        }
    }

    private record Neutral(Item item, boolean crouching, int tick, Attachment weapon,
                           PartPose body, PartPose head, PartPose rightArm, PartPose leftArm) {
        private Neutral(PlayerModel<?> model, Item item, boolean crouching, int tick, Attachment weapon) {
            this(item, crouching, tick, weapon, new PartPose(model.body), new PartPose(model.head),
                    new PartPose(model.rightArm), new PartPose(model.leftArm));
        }

        private void blendInto(PlayerModel<?> model, float entry) {
            float idle = 1 - entry;
            body.blendFrom(model.body, idle);
            head.blendFrom(model.head, idle);
            model.hat.copyFrom(model.head);
            rightArm.blendFrom(model.rightArm, idle);
            leftArm.blendFrom(model.leftArm, idle);
        }
    }

    private record Attachment(Vector3f position, Quaternionf rotation) {
        private static Attachment capture(AnimationApplier animation) {
            var p = animation.get3DTransform("rightItem", TransformType.POSITION, Vec3f.ZERO);
            var r = animation.get3DTransform("rightItem", TransformType.ROTATION, Vec3f.ZERO);
            var vanilla = Axis.XP.rotationDegrees(-90).mul(Axis.YP.rotationDegrees(180));
            var position = new Vector3f(1 + p.getX(), 2 + p.getY(), -10 + p.getZ()).rotate(vanilla);
            return new Attachment(position, vanilla.mul(FocusPose.rotation(r)));
        }
    }

    private record PartPose(float x, float y, float z, float pitch, float yaw, float roll) {
        private PartPose(ModelPart part) {
            this(part.x, part.y, part.z, part.xRot, part.yRot, part.zRot);
        }

        private void blendFrom(ModelPart part, float weight) {
            part.setPos(Mth.lerp(weight, part.x, x), Mth.lerp(weight, part.y, y), Mth.lerp(weight, part.z, z));
            part.setRotation(angle(weight, part.xRot, pitch), angle(weight, part.yRot, yaw), angle(weight, part.zRot, roll));
        }

        private static float angle(float weight, float start, float end) {
            return start + weight * Mth.wrapDegrees((end - start) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
        }
    }
}
