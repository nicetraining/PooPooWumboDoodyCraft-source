package com.fartypoopy.sexmod.client;

import com.fartypoopy.sexmod.client.geo.Bone;
import com.fartypoopy.sexmod.client.geo.BonePass;
import com.fartypoopy.sexmod.entity.CompanionAction;
import com.fartypoopy.sexmod.entity.CompanionEntity;
import com.fartypoopy.sexmod.entity.CompanionKind;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerSkin;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import software.bernie.geckolib.animation.state.BoneSnapshot;
import software.bernie.geckolib.cache.model.GeoBone;
import software.bernie.geckolib.cache.model.GeoQuad;
import software.bernie.geckolib.cache.model.GeoVertex;
import software.bernie.geckolib.cache.model.cuboid.CuboidGeoBone;
import software.bernie.geckolib.cache.model.cuboid.GeoCube;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.base.BoneSnapshots;
import software.bernie.geckolib.renderer.base.GeoRenderState;
import software.bernie.geckolib.renderer.base.RenderPassInfo;
import software.bernie.geckolib.util.RenderUtil;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The girls. Since GeckoLib 5.4 (Minecraft 1.21.11) a bone's pose only exists while a render pass runs and the drawing
 * itself happens later, when Minecraft flushes its submitted geometry. The model is therefore walked once when she is
 * submitted: everything the old per-bone render did (items held at bones, render type / colour / UV changes that carry
 * to the children, hidden heads, tracked bone positions, the soft parts) is decided there, and the quads are drawn from
 * that walk when the geometry is flushed.
 */
public final class CompanionRenderer<R extends LivingEntityRenderState & GeoRenderState>
        extends GeoEntityRenderer<CompanionEntity, R> {
    /** The girl a render state was made from. */
    public static final DataTicket<CompanionEntity> COMPANION = DataTicket.create("sexmod_companion", CompanionEntity.class);
    /** This frame's bones of the girl a render state belongs to. */
    public static final DataTicket<Frame> FRAME = DataTicket.create("sexmod_frame", Frame.class);

    public CompanionRenderer(EntityRendererProvider.Context context) {
        super(context, new CompanionModel());
        this.shadowRadius = 0.2F;
        this.withRenderLayer(new SkirtLayer<>(this));
        this.withRenderLayer(new ClothLayer<>(this));
        this.withRenderLayer(new GalathMeshLayer<>(this));
    }

    @Override
    public void addRenderData(CompanionEntity entity, Void relatedObject, R renderState, float partialTick) {
        renderState.addGeckolibData(COMPANION, entity);
    }

    /** Original: Molang values set before the controllers run (the Kobold's size, Galath aiming at the viewer). */
    @Override
    public void setMolangQueryValues(CompanionEntity entity, Void relatedObject, R renderState, float partialTick) {
        super.setMolangQueryValues(entity, relatedObject, renderState, partialTick);
        ((CompanionModel) this.getGeoModel()).applyMolangQueries(entity, partialTick);
    }

    @Override
    public RenderType getRenderType(R renderState, Identifier texture) {
        // original d_: every girl is drawn with blending on (SRC_ALPHA, ONE_MINUS_SRC_ALPHA), so half transparent
        // texels stay half transparent (the slime's hat and bed slime, wing membranes) instead of GeckoLib's cutout
        return RenderTypes.entityTranslucent(texture);
    }

    /** Her body yaw as the renderer turns her, after the tweaks the render makes to it (GeckoLib 5 reads it from the state). */
    private static void refreshYaw(GeoRenderState state, CompanionEntity entity, float partialTick) {
        if (state instanceof net.minecraft.client.renderer.entity.state.EntityRenderState captured && GuiEntities.inGui(captured)) {
            return; // a screen drew her: her entity has its own yaw back by now, the state keeps the screen's
        }
        state.addGeckolibData(software.bernie.geckolib.constant.DataTickets.ENTITY_BODY_YAW,
                net.minecraft.util.Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot));
    }

    // ---- bone positions between frames ------------------------------------------------------------------------------

    /** The bone of this entity as of the last frame she was drawn, or null before that. */
    private static Bone lastBone(int entityId, String name) {
        BonePass pass = BonePass.last(entityId);
        Bone bone = pass == null ? null : pass.get(name);
        return bone != null && bone.tracked() ? bone : null;
    }

    /** The animated {@code girlCam} bone as of the last frame this entity was drawn, or null. */
    public static Bone girlCam(int entityId) {
        return lastBone(entityId, "girlCam");
    }

    /** The animated {@code boyCam} bone as of the last frame this entity was drawn, or null. */
    public static Bone boyCam(int entityId) {
        return lastBone(entityId, "boyCam");
    }

    /** Any bone of this entity as of her last drawn frame (the layers and helpers that used GeckoLib's tracked bones). */
    public static Bone tracked(CompanionEntity entity, String name) {
        return lastBone(entity.getId(), name);
    }

    /**
     * Original f_.b(name): where a bone of this companion was in the last frame, relative to the entity and turned into world
     * directions (the same correction as the first-person camera uses), or null before it has been drawn.
     */
    static net.minecraft.world.phys.Vec3 boneOffset(CompanionEntity entity, String name) {
        Bone bone = lastBone(entity.getId(), name);
        if (bone == null) {
            return null;
        }
        // local, not world minus her position: the world one holds her position of the frame she was last drawn in,
        // a tick of her movement off once a tick has passed (in flight the daughter on her head jumped about)
        org.joml.Vector3d position = bone.getLocalPosition();
        double ox = position.x;
        double oz = position.z;
        double angle = Math.toRadians(180.0F - net.minecraft.util.Mth.rotLerp(1.0F, entity.yBodyRotO, entity.yBodyRot));
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        return new net.minecraft.world.phys.Vec3(ox * cos + oz * sin, position.y, -ox * sin + oz * cos);
    }

    // ---- what decides whether and where she is drawn ------------------------------------------------------------------

    /** Original: no shadow while she rides her mother, while a goblin is lifted or sits on a shoulder. */
    @Override
    protected float getShadowRadius(R renderState) {
        CompanionEntity entity = renderState.getGeckolibData(COMPANION);
        if (entity == null) {
            return 0.2F;
        }
        if (ManglelieRide.riding(entity)) {
            return 0.0F;
        }
        if (entity.goblin() != null && entity.goblinCarrier().isPresent()) {
            int state = entity.goblinState();
            if (state == com.fartypoopy.sexmod.entity.GoblinBehavior.PICK_UP || state == com.fartypoopy.sexmod.entity.GoblinBehavior.SHOULDER) {
                return 0.0F;
            }
        }
        return 0.2F;
    }

    @Override
    public void submit(R renderState, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        boolean wasPicker = PlayerFormClient.drawingPickerPlayer;
        PlayerFormClient.drawingPickerPlayer = wasPicker || GuiEntities.picker(renderState);
        try {
            this.submitCaptured(renderState, poseStack, collector, camera);
        } finally {
            PlayerFormClient.drawingPickerPlayer = wasPicker;
        }
    }

    private void submitCaptured(R renderState, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        CompanionEntity entity = renderState.getGeckolibData(COMPANION);
        float partialTick = renderState.partialTick;
        if (entity == null) {
            return;
        }
        if (entity.isPlayerForm() && !PlayerFormClient.drawingForm
                && !com.fartypoopy.sexmod.entity.PlayerForms.goblinCarried(entity)) {
            return; // original e_: a form is drawn in place of its player, never on its own (a carried goblin: on her carrier)
        }
        var scene = entity.currentScene();
        if (scene != null && scene.hidesEntity()) {
            return;
        }
        if (entity.kind() == CompanionKind.GALATH && entity.bossFlag(com.fartypoopy.sexmod.entity.GalathBoss.F_KNOCKED)) {
            // original da.d(f_): knocked out she faces the way she flies; nearly still she keeps the last such yaw
            double dx = entity.getX() - entity.xOld;
            double dz = entity.getZ() - entity.zOld;
            if (Math.abs(dx) + Math.abs(dz) >= 0.05F) {
                entity.galathKnockYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0D);
            }
            entity.yBodyRot = entity.galathKnockYaw;
            entity.yBodyRotO = entity.galathKnockYaw;
        }
        if (entity.goblin() != null && entity.goblinState() == com.fartypoopy.sexmod.entity.GoblinBehavior.AWAIT_PICK_UP) {
            // original e3 end of breeding: b(0.0F) with the position lock (a(true)) draws both guards at yaw 0; ci then
            // turns the body bone to the player by an angle that assumes exactly that yaw. Her own look AI had turned
            // the body as well, so one of the two ended up facing away from the player
            entity.yBodyRot = 0.0F;
            entity.yBodyRotO = 0.0F;
            entity.yHeadRot = 0.0F;
            entity.yHeadRotO = 0.0F;
            entity.setYRot(0.0F);
            entity.yRotO = 0.0F;
        }
        if (entity.kind() == CompanionKind.GALATH && entity.action() == CompanionAction.GALATH_MASTURBATE) {
            // original da.b(f_): body and head stay on the yaw she was given (back turned to her owner)
            float yaw = entity.getYRot();
            entity.yBodyRot = yaw;
            entity.yBodyRotO = yaw;
            entity.yHeadRot = yaw;
            entity.yHeadRotO = yaw;
            entity.yRotO = yaw;
        }
        if (entity.kind() == CompanionKind.MANGLELIE && motherHugging(entity)) {
            return; // original dh.d(f8): while her mother hugs her, she is part of the mother's combined model
        }
        if (entity.kind() == CompanionKind.MANGLELIE && !manglelieShown(entity)) {
            return;
        }
        if (entity.goblin() != null && entity.goblinCarrier().isPresent()
                && submitCarriedGoblin(entity, renderState, partialTick, poseStack, collector, camera)) {
            return;
        }
        if (ManglelieRide.riding(entity)) {
            // original f8.a(Vec3d, float): she is drawn on her mother's animated mangPos bone, not at a fixed height
            CompanionEntity mother = ManglelieRide.mother(entity);
            net.minecraft.world.phys.Vec3 seat = mother == null ? null : boneOffset(mother, "mangPos");
            if (seat != null) {
                net.minecraft.world.phys.Vec3 at = mother.getPosition(partialTick).add(seat);
                net.minecraft.world.phys.Vec3 self = entity.getPosition(partialTick);
                poseStack.pushPose();
                poseStack.translate(at.x - self.x, at.y - self.y, at.z - self.z);
                refreshYaw(renderState, entity, partialTick);
                super.submit(renderState, poseStack, collector, camera);
                poseStack.popPose();
                return;
            }
        }
        refreshYaw(renderState, entity, partialTick);
        super.submit(renderState, poseStack, collector, camera);
        this.submitChargingBalls(entity, partialTick, poseStack, collector);
    }

    /**
     * Original f_$a RenderWorldLastEvent: while Galath summons (ticks 9 to 30) an energy ball grows in each hand that will
     * throw one, drawn at her energyBallR / energyBallL bones with size (tick - 9) / 21.
     */
    private void submitChargingBalls(CompanionEntity entity, float partialTick, PoseStack poseStack, SubmitNodeCollector collector) {
        if (entity.kind() != CompanionKind.GALATH || entity.bossState() != com.fartypoopy.sexmod.entity.GalathBoss.S_SUMMON) {
            return;
        }
        int tick = entity.summonTick();
        if (tick < 9 || tick > 30) {
            return;
        }
        double size = (tick - 9) / 21.0D;
        String[] bones = {"energyBallR", "energyBallL"};
        int[] flags = {com.fartypoopy.sexmod.entity.GalathBoss.F_ORB_RIGHT, com.fartypoopy.sexmod.entity.GalathBoss.F_ORB_LEFT};
        for (int i = 0; i < 2; i++) {
            net.minecraft.world.phys.Vec3 offset = entity.bossFlag(flags[i]) ? boneOffset(entity, bones[i]) : null;
            if (offset == null) {
                continue;
            }
            poseStack.pushPose();
            poseStack.translate(offset.x, offset.y, offset.z);
            EnergyBallRenderer.draw(entity.level().getGameTime(), partialTick, size, poseStack, collector);
            poseStack.popPose();
        }
    }

    /** True while the goblin on the local player's shoulder is drawn in first person (original dy.u): her legs and chest sway. */
    static boolean goblinFirstPersonShoulder;
    /** Original dy.x / dy.N: the sway the carrier's view movement gives the goblin (forwards/pitch and sideways). */
    static float goblinSwayX;
    static float goblinSwayZ;
    private static float swayPrevYaw;
    private static float swayPrevPitch;

    private static boolean carryState(CompanionEntity goblin, int state) {
        if (state == com.fartypoopy.sexmod.entity.GoblinBehavior.THROWING) {
            // only until she is let go (phase 15): after that she flies on her own and is drawn where she is,
            // not still in front of the thrower while her shadow flies off
            return goblin.goblinPhase() < 15;
        }
        return state == com.fartypoopy.sexmod.entity.GoblinBehavior.CATCH
                || state == com.fartypoopy.sexmod.entity.GoblinBehavior.CATCH_BJ
                || state == com.fartypoopy.sexmod.entity.GoblinBehavior.CATCH_BJ_IDLE
                || state == com.fartypoopy.sexmod.entity.GoblinBehavior.PICK_UP
                || state == com.fartypoopy.sexmod.entity.GoblinBehavior.THROWING;
    }

    /** Original am (first person hold on the camera) and dy.a (where and how a carried goblin is drawn for everyone else). */
    private boolean submitCarriedGoblin(CompanionEntity goblin, R renderState, float partial, PoseStack poseStack,
                                        SubmitNodeCollector collector, CameraRenderState camera) {
        int state = goblin.goblinState();
        boolean shoulder = state == com.fartypoopy.sexmod.entity.GoblinBehavior.SHOULDER;
        if (!carryState(goblin, state) && !shoulder) {
            return false;
        }
        java.util.UUID carrierId = goblin.goblinCarrier().get();
        Player carrier = goblin.level().getPlayerByUUID(carrierId);
        Minecraft minecraft = Minecraft.getInstance();
        if (carrier == null || minecraft.player == null) {
            return false;
        }
        boolean first = minecraft.options.getCameraType().isFirstPerson();
        boolean localCarrier = minecraft.player.getUUID().equals(carrierId);
        net.minecraft.world.phys.Vec3 self = goblin.getPosition(partial);
        net.minecraft.world.phys.Vec3 target = self;
        float yaw = Float.NaN;
        float previousYaw = Float.NaN;
        float tilt = 0.0F;
        boolean sneaking = carrier.isShiftKeyDown();
        if (localCarrier && first) {
            net.minecraft.client.player.LocalPlayer me = minecraft.player;
            net.minecraft.world.phys.Vec3 feet = me.getPosition(partial);
            updateSway(me);
            if (shoulder) {
                // original dy.a: the goblin sits beside the view, bobbing with the camera
                float yawRad = me.getYRot();
                double side = net.minecraft.util.Mth.lerp(minecraft.options.fov().get() / 110.0F, -0.1F, 0.2F);
                double radians = Math.toRadians(yawRad);
                double dx = -Math.cos(radians) * side;
                double dz = -Math.sin(radians) * side;
                float walk = me.avatarState().getBackwardsInterpolatedWalkDistance(partial);
                float bob = me.avatarState().getInterpolatedBob(partial);
                double swing = Math.sin(walk * Math.PI) * bob * 0.5D;
                target = feet.add(dx + Math.cos(radians) * swing, Math.abs(Math.cos(walk * Math.PI) * bob) - (sneaking ? 0.075D : 0.0D),
                        dz + Math.sin(radians) * swing);
                yaw = me.getYRot();
                previousYaw = me.yRotO;
                goblinFirstPersonShoulder = true;
            } else {
                net.minecraft.world.phys.Vec3 look = me.getLookAngle();
                target = feet.add(look.x, look.y + me.getEyeHeight(), look.z);
                yaw = me.getYRot() + 180.0F;
                previousYaw = yaw;
                tilt = me.getXRot();
            }
        } else {
            net.minecraft.world.phys.Vec3 at = carrier.getPosition(partial);
            if (state == com.fartypoopy.sexmod.entity.GoblinBehavior.PICK_UP) {
                previousYaw = carrier.yHeadRotO; // the carrier's head turns the goblin while she is lifted
                yaw = carrier.yHeadRot;
            } else if (shoulder) {
                target = at.add(0.0D, sneaking ? -0.32D : 0.0D, 0.0D);
                yaw = net.minecraft.util.Mth.rotLerp(partial, carrier.yBodyRotO, carrier.yBodyRot);
                previousYaw = yaw;
            } else {
                target = at;
                if (state != com.fartypoopy.sexmod.entity.GoblinBehavior.THROWING) {
                    yaw = carrier.getYRot();
                    previousYaw = yaw;
                }
            }
        }
        if (!Float.isNaN(yaw)) {
            goblin.yBodyRotO = Float.isNaN(previousYaw) ? yaw : previousYaw;
            goblin.yBodyRot = yaw;
        }
        poseStack.pushPose();
        poseStack.translate(target.x - self.x, target.y - self.y, target.z - self.z);
        if (tilt != 0.0F) {
            double yawRad = Math.toRadians(minecraft.player.getYRot());
            poseStack.mulPose(new org.joml.Quaternionf().rotationAxis((float) Math.toRadians(tilt),
                    (float) Math.cos(yawRad), 0.0F, (float) Math.sin(yawRad)));
        }
        refreshYaw(renderState, goblin, partial);
        super.submit(renderState, poseStack, collector, camera);
        poseStack.popPose();
        goblinFirstPersonShoulder = false;
        return true;
    }

    /** Original am.a: the view movement is eased into the sway the first-person goblin shows. */
    private static void updateSway(Player me) {
        float yaw = me.getYRot();
        float pitch = -me.getXRot();
        float strafe = me instanceof net.minecraft.client.player.LocalPlayer local ? local.input.getMoveVector().x : 0.0F;
        float forward = me instanceof net.minecraft.client.player.LocalPlayer local ? local.input.getMoveVector().y : 0.0F;
        float n = strafe * 10.0F + -(yaw - swayPrevYaw) * 3.0F;
        n = goblinSwayZ + (n - goblinSwayZ) * 0.1F;
        float x = (float) (forward * -10.0D + (float) me.getDeltaMovement().y * -20.0D) + -(pitch - swayPrevPitch) * 3.0F;
        x = goblinSwayX + (x - goblinSwayX) * 0.1F;
        swayPrevYaw = yaw;
        swayPrevPitch = pitch;
        goblinSwayZ = n;
        goblinSwayX = x;
    }

    @Override
    public boolean shouldRender(CompanionEntity entity, net.minecraft.client.renderer.culling.Frustum frustum,
                                double camX, double camY, double camZ) {
        if (entity.goblin() != null && entity.goblinCarrier().isPresent() && Minecraft.getInstance().player != null
                && Minecraft.getInstance().options.getCameraType().isFirstPerson()
                && entity.goblinCarrier().get().equals(Minecraft.getInstance().player.getUUID())) {
            return true; // original am drew her from RenderWorldLast, outside the frustum test
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && (entity.scenePartnerId().filter(minecraft.player.getUUID()::equals).isPresent()
                || entity.getFirstPassenger() == minecraft.player)) {
            // the first-person camera sits on her boyCam bone as of her last drawn frame; culled once (that bone was
            // still where she stood before the scene, facing away from her new spot), she was never drawn again and
            // the view stayed on an empty field (tamed Galath cowgirl)
            return true;
        }
        return super.shouldRender(entity, frustum, camX, camY, camZ);
    }

    // ---- the render pass --------------------------------------------------------------------------------------------

    /** Everything one frame of one girl needs, from the bone update to the deferred drawing. */
    public static final class Frame {
        final CompanionEntity entity;
        final BonePass bones;
        final float partialTick;
        FormRenderExtras.Pass form;
        boolean hidingFormHead;
        /** Original d_.p: bones a worn custom model hides (their cubes only; child bones still draw). */
        final java.util.Set<String> modelHidden = new java.util.HashSet<>();
        final Map<String, List<String>> attachByBone = new java.util.HashMap<>();
        final List<CustomModelRender.Attachment> attachments = new ArrayList<>();
        Vector3f shadeLight = new Vector3f(0.0F, 1.0F, 0.0F);
        final Map<RenderType, List<Quads>> draws = new LinkedHashMap<>();

        Frame(CompanionEntity entity, BonePass bones, float partialTick) {
            this.entity = entity;
            this.bones = bones;
            this.partialTick = partialTick;
        }

        public BonePass bones() {
            return this.bones;
        }

        public CompanionEntity entity() {
            return this.entity;
        }
    }

    /** One bone's cubes as the walk found them: where (relative to the submitted pose) and how they are drawn. */
    record Quads(CuboidGeoBone bone, Matrix4f pose, Matrix3f normal, int colour, int light, float uShift, boolean shade,
                 Object soft) {
    }

    /** What a bone passes on to its children (original: the render type, buffer and colour handed down). */
    private record Style(RenderType type, int colour, int light, Shift shift) {
        Style with(RenderType type) {
            return new Style(type, this.colour, this.light, this.shift);
        }

        Style colour(int colour) {
            return new Style(this.type, colour, this.light, this.shift);
        }

        Style light(int light) {
            return new Style(this.type, this.colour, light, this.shift);
        }

        Style shifted(float offset) {
            return new Style(this.type, this.colour, this.light, new Shift(offset, this.shift));
        }

        /** The last shift taken off again (original: the wrapper's delegate). */
        Style unshifted() {
            return this.shift == null ? this : new Style(this.type, this.colour, this.light, this.shift.parent());
        }

        float uShift() {
            float total = 0.0F;
            for (Shift s = this.shift; s != null; s = s.parent()) {
                total += s.offset();
            }
            return total;
        }
    }

    private record Shift(float offset, Shift parent) {
    }

    @Override
    public void preRenderPass(RenderPassInfo<R> info, SubmitNodeCollector collector) {
        super.preRenderPass(info, collector);
        CompanionEntity entity = info.renderState().getGeckolibData(COMPANION);
        Frame frame = new Frame(entity, new BonePass(info.model()), info.renderState().partialTick);
        info.renderState().addGeckolibData(FRAME, frame);
        frame.form = entity.isPlayerForm() ? FormRenderExtras.begin(entity, frame.partialTick) : null;
        CustomModelRender.prepare(entity, frame.modelHidden, frame.attachByBone);
    }

    /** The model's own changes to the animated pose (original setCustomAnimations), kept for the whole pass. */
    @Override
    public void adjustModelBonesForRender(RenderPassInfo<R> info, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(info, snapshots);
        Frame frame = info.renderState().getGeckolibData(FRAME);
        if (frame == null) {
            return;
        }
        frame.bones.beginUpdate(snapshots);
        try {
            ((CompanionModel) this.getGeoModel()).customAnimations(frame.bones, frame.entity, info.renderState(), frame.partialTick);
        } finally {
            frame.bones.endUpdate();
        }
    }

    /** Original d_ preRender: the Kobold's body size, her appearance scale, Allie shrinking and rising as she fades. */
    @Override
    public void scaleModelForRender(RenderPassInfo<R> info, float widthScale, float heightScale) {
        super.scaleModelForRender(info, widthScale, heightScale);
        CompanionEntity entity = info.renderState().getGeckolibData(COMPANION);
        float partialTick = info.renderState().partialTick;
        PoseStack poseStack = info.poseStack();
        float baseScale = entity.kind() == CompanionKind.KOBOLD ? 0.75F + entity.koboldSize() : 1.0F;
        float scale = baseScale * entity.appearanceScale();
        if (entity.allieFadeStart >= 0L && entity.level() != null) {
            // original d8: while she fades out she shrinks to U and rises by 3 - 3U
            float u = Math.max(0.0F, 1.0F - (entity.level().getGameTime() + partialTick - entity.allieFadeStart) / 33.0F);
            poseStack.translate(0.0F, 3.0F - 3.0F * u, 0.0F);
            scale *= u;
        }
        poseStack.scale(scale, scale, scale);
    }

    /** Original d_.b(T, f, f, f): a form whose player glides on an elytra lies in the flight direction like the player. */
    @Override
    protected void applyRotations(RenderPassInfo<R> info, PoseStack poseStack, float nativeScale) {
        super.applyRotations(info, poseStack, nativeScale);
        CompanionEntity entity = info.renderState().getGeckolibData(COMPANION);
        float partialTick = info.renderState().partialTick;
        if (!entity.isPlayerForm()) {
            return;
        }
        Player owner = FormRenderExtras.owner(entity);
        if (owner == null || !owner.isFallFlying()) {
            return;
        }
        float ticks = owner.getFallFlyingTicks() + partialTick;
        float amount = net.minecraft.util.Mth.clamp(ticks * ticks / 100.0F, 0.0F, 1.0F);
        poseStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(amount * (-90.0F - owner.getXRot())));
        net.minecraft.world.phys.Vec3 look = owner.getViewVector(partialTick);
        net.minecraft.world.phys.Vec3 motion = owner.getDeltaMovement();
        double speed = motion.x * motion.x + motion.z * motion.z;
        double facing = look.x * look.x + look.z * look.z;
        if (speed > 0.0D && facing > 0.0D) {
            double cos = (motion.x * look.x + motion.z * look.z) / (Math.sqrt(speed) * Math.sqrt(facing));
            double side = motion.x * look.z - motion.z * look.x;
            poseStack.mulPose(com.mojang.math.Axis.YP.rotation((float) (Math.signum(side) * Math.acos(Math.min(1.0D, cos)))));
        }
    }

    /** The walk over her bones, then one deferred geometry per render type the walk ended up using. */
    @Override
    public void submitRenderTasks(RenderPassInfo<R> info, OrderedSubmitNodeCollector collector, RenderType renderType) {
        Frame frame = info.renderState().getGeckolibData(FRAME);
        if (frame == null || renderType == null) {
            return;
        }
        PoseStack poseStack = info.poseStack();
        Matrix4f submitted = new Matrix4f(poseStack.last().pose());
        Matrix4f toSubmitted = new Matrix4f(submitted).invert();
        Matrix3f toSubmittedNormal = new Matrix3f(poseStack.last().normal()).invert();
        int light = info.packedLight();
        Style root = new Style(renderType, info.renderColor(), light, null);
        info.renderPosed(() -> {
            frame.shadeLight = LightTint.lightInModelSpace(frame.entity, frame.partialTick);
            Matrix4f entityFrame = info.getPreRenderMatrixState();
            Matrix4f modelFrame = info.getModelRenderMatrixState();
            net.minecraft.world.phys.Vec3 position = info.renderState().getGeckolibData(software.bernie.geckolib.constant.DataTickets.POSITION);
            Walk walk = new Walk(frame, info, collector, toSubmitted, toSubmittedNormal, entityFrame, modelFrame, position);
            try {
                for (GeoBone bone : info.model().topLevelBones()) {
                    walk.bone(bone, poseStack, root);
                }
            } finally {
                frame.bones.endWalk();
            }
            JigglePhysics.capture(frame.entity, frame.bones, frame.partialTick);
        });
        frame.bones.publish(frame.entity.getId());
        int overlay = info.packedOverlay();
        for (Map.Entry<RenderType, List<Quads>> group : frame.draws.entrySet()) {
            List<Quads> quads = group.getValue();
            Vector3f shadeLight = frame.shadeLight;
            collector.submitCustomGeometry(poseStack, group.getKey(), (pose, consumer) -> draw(quads, pose, consumer, overlay, shadeLight));
        }
        for (CustomModelRender.Attachment attachment : frame.attachments) {
            CustomModelRender.draw(attachment, collector, light, frame.shadeLight);
        }
    }

    /** One walk over the bones: the old per-bone render, minus the drawing itself. */
    private final class Walk {
        private final Frame frame;
        private final CompanionEntity entity;
        private final RenderPassInfo<R> info;
        private final OrderedSubmitNodeCollector collector;
        private final Matrix4f toSubmitted;
        private final Matrix3f toSubmittedNormal;
        private final Matrix4f entityFrame;
        private final Matrix4f modelFrame;
        private final net.minecraft.world.phys.Vec3 position;

        Walk(Frame frame, RenderPassInfo<R> info, OrderedSubmitNodeCollector collector, Matrix4f toSubmitted, Matrix3f toSubmittedNormal,
             Matrix4f entityFrame, Matrix4f modelFrame, net.minecraft.world.phys.Vec3 position) {
            this.frame = frame;
            this.entity = frame.entity;
            this.info = info;
            this.collector = collector;
            this.toSubmitted = toSubmitted;
            this.toSubmittedNormal = toSubmittedNormal;
            this.entityFrame = entityFrame;
            this.modelFrame = modelFrame;
            this.position = position;
        }

        void bone(GeoBone geo, PoseStack poseStack, Style style) {
            Bone bone = this.frame.bones.wrap(geo);
            CompanionEntity entity = this.entity;
            float partialTick = this.frame.partialTick;
            SubmitNodeCollector items = (SubmitNodeCollector) this.collector;
            if (entity.kind() == CompanionKind.MANGLELIE
                    && entity.currentScene() == com.fartypoopy.sexmod.entity.CompanionScene.MANGLELIE_THREESOME
                    && bone.getParent() != null && bone.getParent().getParent() == null
                    && !bone.getName().equals("steve") && !bone.getName().equals("body2")) {
                return; // original dh: in the threesome only the combined model's player and daughter halves are drawn
            }
            boolean gui = GuiEntities.inGui(this.info.renderState());
            if (entity.isPlayerForm() && this.frame.form != null) {
                FormRenderExtras.elytra(entity, this.frame.form, bone, poseStack, items, style.light());
                FormRenderExtras.heldItem(entity, this.frame.form, bone, poseStack, items, style.light());
            }
            if (!entity.isPlayerForm()) {
                NpcItems.draw(entity, bone, poseStack, items, style.light(), partialTick);
            }
            if (bone.getName().equals("Head2")) {
                // original d_.c() / em.n(): the partner's head is skipped while the local player is that partner (em.ae(),
                // also before the scene, e.g. the payment) in first person. Children (the camera bone) still update.
                Minecraft minecraft = Minecraft.getInstance();
                boolean localPartner = minecraft.player != null
                        && (entity.scenePartnerId().filter(minecraft.player.getUUID()::equals).isPresent()
                        || entity.getFirstPassenger() == minecraft.player); // riding: ae() is the rider in 1.12 too
                bone.setHidden(localPartner && minecraft.options.getCameraType().isFirstPerson());
                bone.setChildrenHidden(false); // setHidden also hides children, which would freeze the camera bone
            }
            if (bone.getName().equalsIgnoreCase("steve")) {
                // original d_.a(GeoModel, ...): the steve bone always wears a player skin (the partner's, else the local
                // player's), also outside a scene such as the payment arm-up
                style = style.with(RenderTypes.entityTranslucent(partnerSkin(entity).body().texturePath()));
            }
            if (isPartnerProp(bone)) {
                // original d_: the skin gets two painted patches (0,0,4,3 skin tone; 4,0,3,3 pink) that this mesh samples
                style = style.with(RenderTypes.entityCutoutNoCull(propTexture()));
            }
            if (bone.getName().equals("body2") && CompanionModel.combinedModel(entity)) {
                // original da: in the combined model the daughter's half (body2) is drawn with her own texture
                style = style.with(RenderTypes.entityCutoutNoCull(Identifier.fromNamespaceAndPath(
                        "sexmod", "textures/entity/manglelie/manglelie.png")));
            }
            if (entity.allieFadeStart >= 0L && entity.level() != null) {
                float fade = 1.0F - (entity.level().getGameTime() + partialTick - entity.allieFadeStart) / 33.0F;
                if (fade <= 0.0F) {
                    return;
                }
                style = style.with(RenderTypes.entityTranslucent(getTextureLocation(this.info.renderState())))
                        .colour((Math.min(255, (int) (fade * 255.0F)) << 24) | (style.colour() & 0xFFFFFF));
            }
            if (entity.kind() == CompanionKind.GALATH && Minecraft.getInstance().options.getCameraType().isFirstPerson()
                    && underBone(bone, "steve", "body2") && !isPartnerProp(bone)) { // d_: cock / ball bones keep alpha 1
                // original da with f_.v(): in first person the player ("steve") and the daughter ("body2") are drawn half
                // transparent in the corrupt scene (the intro only after setCamCorrupt); Galath herself stays opaque
                String animation = GalathMeshLayer.playing(entity);
                if (animation.equals("animation.galath.corrupt_slow") || animation.equals("animation.galath.corrupt_soft")
                        || animation.equals("animation.galath.corrupt_hard") || animation.equals("animation.galath.corrupt_cum")
                        || (animation.equals("animation.galath.corrupt_intro") && entity.galathCorruptCam)) {
                    style = style.with(RenderTypes.entityTranslucent(underBone(bone, "steve", "steve")
                                    ? partnerSkin(entity).body().texturePath()
                                    : Identifier.fromNamespaceAndPath("sexmod", "textures/entity/manglelie/manglelie.png")))
                            .colour(0x80000000 | (style.colour() & 0xFFFFFF));
                }
            }
            if (entity.kind() == CompanionKind.KOBOLD) {
                style = style.colour(koboldTint(entity, bone.getName(), style.colour()));
            }
            if (entity.kind() == CompanionKind.GALATH && bone.getName().equals("pentagram")
                    && "animation.galath.give_coin".equals(GalathMeshLayer.playing(entity))) {
                // original da: the pentagram turns from grey to pink and glows brighter between ticks 105 and 125 of the coin scene
                float glow = (net.minecraft.util.Mth.clamp(GalathMeshLayer.elapsed(entity, "animation.galath.give_coin", partialTick),
                        105.0F, 125.0F) - 105.0F) / 20.0F;
                int r = (int) (255.0F * net.minecraft.util.Mth.lerp(glow, 0.44705883F, 0.84705883F));
                int g = (int) (255.0F * net.minecraft.util.Mth.lerp(glow, 0.44705883F, 0.11764706F));
                int b = (int) (255.0F * net.minecraft.util.Mth.lerp(glow, 0.44705883F, 0.35686275F));
                int level = (int) (net.minecraft.util.Mth.lerp(glow, 120.0F, 240.0F) / 16.0F);
                style = style.colour(0xFF000000 | (r << 16) | (g << 8) | b)
                        .light(net.minecraft.client.renderer.LightTexture.pack(level, level));
            }
            net.minecraft.world.entity.EquipmentSlot armourSlot = CompanionModel.armourSlot(bone.getName().toLowerCase(java.util.Locale.ROOT));
            if (armourSlot != null && (entity.kind() == CompanionKind.JENNY || entity.kind() == CompanionKind.ELLIE
                    || entity.kind() == CompanionKind.BIA || entity.kind() == CompanionKind.LUNA)
                    && com.fartypoopy.sexmod.entity.ArmourKinds.of(entity.getItemBySlot(armourSlot)) != null) {
                // original d_.a(String, r, g, b): the material picks a 72 pixel wide strip of the texture, leather is dyed
                var material = com.fartypoopy.sexmod.entity.ArmourKinds.of(entity.getItemBySlot(armourSlot));
                int strip = 0;
                if (material == com.fartypoopy.sexmod.entity.ArmourKinds.LEATHER) {
                    strip = 4;
                    int dye = net.minecraft.world.item.component.DyedItemColor.getOrDefault(entity.getItemBySlot(armourSlot), -6265536);
                    style = style.colour((style.colour() & 0xFF000000) | (dye & 0xFFFFFF));
                } else if (material == com.fartypoopy.sexmod.entity.ArmourKinds.CHAIN || material == com.fartypoopy.sexmod.entity.ArmourKinds.IRON) {
                    strip = 2;
                } else if (material == com.fartypoopy.sexmod.entity.ArmourKinds.GOLD) {
                    strip = 1;
                } else if (material == com.fartypoopy.sexmod.entity.ArmourKinds.NETHERITE) {
                    strip = 5; // not in the original (pre-netherite): a recoloured diamond strip added to the textures
                }
                if (strip != 0) {
                    style = style.shifted(72.0F * strip / 4096.0F);
                }
            }
            if (entity.kind() == CompanionKind.KOBOLD && entity.koboldGene(7) == 1) {
                // original dj / de: the second mouth (gene 8) samples the texture 0.078125 to the left; the shift carries
                // to the mouth's children except blowOpening
                if (bone.getName().equals("mouth")) {
                    style = style.shifted(-0.078125F);
                } else if (bone.getName().equals("blowOpening")) {
                    style = style.unshifted();
                }
            }
            if (entity.goblin() != null) {
                style = style.colour(goblinLook(entity, bone, style.colour()));
            }
            if (entity.goblin() != null && entity.goblinFade() < 1.0F) {
                // original dy.a(GeoModel, e3, ...): a vanishing robber is drawn with alpha e3.ar (-0.05 per tick)
                style = style.with(RenderTypes.entityTranslucent(getTextureLocation(this.info.renderState())))
                        .colour(((int) (Math.max(0.0F, entity.goblinFade()) * 255.0F) << 24) | (style.colour() & 0xFFFFFF));
            }
            if (entity.kind() == CompanionKind.GALATH && entity.isPlayerForm()) {
                // original dx.a(String, r, g, b): her clothes show her player's armour - a UV shift per material, leather dyed
                net.minecraft.world.entity.EquipmentSlot slot = switch (bone.getName()) {
                    case "braBoobL", "braBoobR", "armorNippleR", "armorNippleL" -> net.minecraft.world.entity.EquipmentSlot.CHEST;
                    case "turnable", "static", "slip" -> net.minecraft.world.entity.EquipmentSlot.LEGS;
                    case "shinL", "shinR", "sockL", "sockR", "kneeL", "kneeR" -> net.minecraft.world.entity.EquipmentSlot.FEET;
                    default -> null;
                };
                if (slot != null && com.fartypoopy.sexmod.entity.ArmourKinds.of(entity.getItemBySlot(slot)) != null) {
                    var material = com.fartypoopy.sexmod.entity.ArmourKinds.of(entity.getItemBySlot(slot));
                    float shift = -0.1875F;
                    if (material == com.fartypoopy.sexmod.entity.ArmourKinds.GOLD) {
                        shift = -0.15625F;
                    } else if (material == com.fartypoopy.sexmod.entity.ArmourKinds.IRON || material == com.fartypoopy.sexmod.entity.ArmourKinds.CHAIN) {
                        shift = -0.125F;
                    } else if (material == com.fartypoopy.sexmod.entity.ArmourKinds.LEATHER) {
                        shift = -0.09375F;
                        int colour = style.colour();
                        int dye = net.minecraft.world.item.component.DyedItemColor.getOrDefault(entity.getItemBySlot(slot), -6265536);
                        int r = ((colour >> 16) & 0xFF) * ((dye >> 16) & 0xFF) / 255;
                        int g = ((colour >> 8) & 0xFF) * ((dye >> 8) & 0xFF) / 255;
                        int b = (colour & 0xFF) * (dye & 0xFF) / 255;
                        style = style.colour((colour & 0xFF000000) | (r << 16) | (g << 8) | b);
                    }
                    style = style.shifted(shift);
                }
            }

            FormRenderExtras.Pass form = entity.isPlayerForm() ? this.frame.form : null;
            float[] formSaved = null;
            boolean hideHead = false;
            if (form != null) {
                formSaved = FormRenderExtras.poseBone(entity, form, bone);
                hideHead = !this.frame.hidingFormHead && FormRenderExtras.hidesHead(entity, bone);
                if (hideHead) {
                    this.frame.hidingFormHead = true; // her own head and neck (with everything on them) are not drawn, their bones still move
                }
            }
            // original dj.b() / de.b(): the partner ("steve") is drawn after the Kobold's size scale is undone
            boolean unscale = entity.kind() == CompanionKind.KOBOLD && bone.getParent() == null && bone.getName().equals("steve");
            poseStack.pushPose();
            if (unscale) {
                float size = 0.75F + entity.koboldSize();
                poseStack.scale(1.0F / size, 1.0F / size, 1.0F / size);
            }
            Object softBefore = JigglePhysics.enter(entity, bone); // a chest or butt bone: its mesh is bent by the jiggle springs
            try {
                BoneSnapshot snapshot = geo.frameSnapshot;
                if (snapshot != null) {
                    snapshot.translate(poseStack);
                }
                // RenderUtil.prepMatrixForBone, with the pivot this pass may have moved
                Vector3f pivot = this.frame.bones.pivot(geo);
                poseStack.translate(pivot.x / 16.0F, pivot.y / 16.0F, pivot.z / 16.0F);
                float rotX = geo.baseRotX() + (snapshot == null ? 0.0F : snapshot.getRotX());
                float rotY = geo.baseRotY() + (snapshot == null ? 0.0F : snapshot.getRotY());
                float rotZ = geo.baseRotZ() + (snapshot == null ? 0.0F : snapshot.getRotZ());
                if (rotZ != 0.0F) {
                    poseStack.mulPose(com.mojang.math.Axis.ZP.rotation(rotZ));
                }
                if (rotY != 0.0F) {
                    poseStack.mulPose(com.mojang.math.Axis.YP.rotation(rotY));
                }
                if (rotX != 0.0F) {
                    poseStack.mulPose(com.mojang.math.Axis.XP.rotation(rotX));
                }
                if (snapshot != null) {
                    snapshot.scale(poseStack);
                }
                this.frame.bones.track(geo, poseStack.last().pose(), this.entityFrame, this.modelFrame, this.position,
                        snapshot != null && snapshot.isHidden());
                List<String> worn = this.frame.attachByBone.get(bone.getName());
                if (worn != null) {
                    CustomModelRender.capture(poseStack, worn, this.frame.attachments);
                }
                poseStack.translate(-pivot.x / 16.0F, -pivot.y / 16.0F, -pivot.z / 16.0F);
                JigglePhysics.posed(bone, poseStack.last().pose()); // before the hide check: a hidden root's children still draw
                boolean hidden = snapshot != null && snapshot.isHidden();
                if (!hidden && geo instanceof CuboidGeoBone cuboid && cuboid.cubes.length > 0
                        && !this.frame.modelHidden.contains(bone.getName()) && !this.frame.hidingFormHead) {
                    Matrix4f relative = new Matrix4f(this.toSubmitted).mul(poseStack.last().pose());
                    Matrix3f relativeNormal = new Matrix3f(this.toSubmittedNormal).mul(poseStack.last().normal());
                    boolean shade = LightTint.shaded(entity, bone);
                    this.frame.draws.computeIfAbsent(style.type(), t -> new ArrayList<>()).add(new Quads(cuboid, relative,
                            relativeNormal, style.colour(), style.light(), style.uShift(), shade, JigglePhysics.current()));
                }
                if (geo.frameSnapshot == null || !geo.frameSnapshot.areChildrenHidden()) {
                    for (GeoBone child : geo.children()) {
                        this.bone(child, poseStack, style);
                    }
                }
            } finally {
                JigglePhysics.leave(softBefore);
                poseStack.popPose();
                if (formSaved != null) {
                    FormRenderExtras.restore(bone, formSaved);
                }
                if (hideHead) {
                    this.frame.hidingFormHead = false;
                }
            }
        }
    }

    private static final Vector3f UNLIT_NORMAL = new Vector3f(0.0F, 1.0F, 0.0F);

    /**
     * The deferred drawing of what a walk found (original d_ quad loop with gx.a(this, bone, colour, normal): the light tint
     * per quad). GL_LIGHTING was off while a girl was drawn, so only gx's tint shades her; 1.21's entity shaders light by
     * the vertex normal, and an upward normal is fully lit by both level lights.
     */
    private static void draw(List<Quads> list, PoseStack.Pose submitted, VertexConsumer consumer, int overlay, Vector3f shadeLight) {
        Matrix3f toModel = new Matrix3f(submitted.normal()).invert();
        PoseStack poseStack = new PoseStack();
        Vector4f soft = new Vector4f();
        for (Quads quads : list) {
            Object before = JigglePhysics.use(quads.soft());
            try {
                Matrix4f bonePose = new Matrix4f(submitted.pose()).mul(quads.pose());
                Matrix3f boneNormal = new Matrix3f(submitted.normal()).mul(quads.normal());
                boolean displacing = JigglePhysics.displacing();
                for (GeoCube cube : quads.bone().cubes) {
                    poseStack.pushPose();
                    poseStack.last().pose().set(bonePose);
                    poseStack.last().normal().set(boneNormal);
                    cube.translateToPivotPoint(poseStack);
                    cube.rotate(poseStack);
                    cube.translateAwayFromPivotPoint(poseStack);
                    Matrix4f cubePose = poseStack.last().pose();
                    Matrix3f cubeNormal = poseStack.last().normal();
                    for (GeoQuad quad : cube.quads()) {
                        if (quad == null) {
                            continue;
                        }
                        int colour = quads.colour();
                        if (quads.shade()) {
                            Vector3f normal = cubeNormal.transform(quad.normalVec());
                            RenderUtil.fixInvertedFlatCube(cube, normal);
                            colour = LightTint.tint(colour, normal, toModel, shadeLight);
                        }
                        for (GeoVertex vertex : quad.vertices()) {
                            if (displacing) {
                                JigglePhysics.displace(new Vector3f(vertex.posX(), vertex.posY(), vertex.posZ()), cubePose, soft);
                            } else {
                                cubePose.transform(soft.set(vertex.posX(), vertex.posY(), vertex.posZ(), 1.0F));
                            }
                            consumer.addVertex(soft.x(), soft.y(), soft.z(), colour, vertex.texU() + quads.uShift(), vertex.texV(),
                                    overlay, quads.light(), UNLIT_NORMAL.x(), UNLIT_NORMAL.y(), UNLIT_NORMAL.z());
                        }
                    }
                    poseStack.popPose();
                }
            } finally {
                JigglePhysics.use(before);
            }
        }
    }

    // ---- name tags --------------------------------------------------------------------------------------------------

    /** Original dj / dm: a Kobold's tribe after her name, a form shows her player's name. */
    @Override
    protected net.minecraft.network.chat.Component getNameTag(CompanionEntity entity) {
        if (entity.isPlayerForm()) {
            Player owner = FormRenderExtras.owner(entity);
            return owner != null ? owner.getDisplayName() : entity.getDisplayName();
        }
        if (entity.kind() == CompanionKind.KOBOLD && !"null".equals(entity.tribeName())) {
            // original dj: her name, then " -tribe-" in her colour
            return entity.getName().copy().append(net.minecraft.network.chat.Component.literal(" -" + entity.tribeName() + "-")
                    .withStyle(entity.bodyColor().chat()));
        }
        return super.getNameTag(entity);
    }

    @Override
    protected void submitNameTag(R renderState, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        CompanionEntity entity = renderState.getGeckolibData(COMPANION);
        if (entity == null) {
            super.submitNameTag(renderState, poseStack, collector, camera);
            return;
        }
        float partialTick = renderState.partialTick;
        poseStack.pushPose();
        if (entity.isPlayerForm()) {
            // original dm: the label at y + i() (+ the usual half block), a quarter lower while she sneaks
            Player owner = FormRenderExtras.owner(entity);
            poseStack.translate(0.0F, FormRenderExtras.nameTagHeight(entity, partialTick) - entity.getBbHeight()
                    - (owner != null && owner.isCrouching() ? 0.25F : 0.0F), 0.0F);
        } else {
            poseStack.translate(0.0F, labelOffset(entity), 0.0F);
        }
        super.submitNameTag(renderState, poseStack, collector, camera);
        poseStack.popPose();
    }


    private static final java.util.Map<String, int[]> GOBLIN_FIELDS = new java.util.HashMap<>();
    private static final java.util.Set<String> GOBLIN_SKIN = java.util.Set.of("meatTorso", "meatCheekR", "meatCheekL", "meatFootR",
            "meatFootL", "meatShinR", "meatShinL", "meatLegL", "meatLegR", "nippleR", "nippleL", "preggy", "shoeL", "shoeR",
            "frontAndInside", "Lside", "Rside", "cheekR", "cheekL", "fuckhole", "head", "nose", "neck", "armL", "lowerArmL",
            "armR", "lowerArmR", "torso", "LegL", "LegR", "shinL", "shinR");
    private static final java.util.Set<String> GOBLIN_LASHES = java.util.Set.of("lashR", "lashL", "closedR", "closedL", "browL", "browR");

    /** Original dy: ears, hair and crown pick their bones from the model string; every bone is tinted by name. */
    private static int goblinLook(CompanionEntity entity, Bone bone, int renderColor) {
        int[] fields = GOBLIN_FIELDS.computeIfAbsent(entity.goblinModel(), com.fartypoopy.sexmod.entity.GoblinModel::parse);
        String name = bone.getName();
        if (fields.length >= 10) {
            switch (name) {
                case "earL" -> goblinEar(bone, fields[0], fields[1], fields[3]);
                case "earR" -> goblinEar(bone, fields[0], fields[2], fields[4]);
                case "hair" -> goblinSelect(bone, fields[5]);
                default -> {
                }
            }
            if (name.contains("crown")) {
                bone.setHidden(fields[9] == 0);
            }
        }
        int rgb = com.fartypoopy.sexmod.entity.GoblinModel.tint(name, fields, GOBLIN_SKIN, GOBLIN_LASHES);
        return rgb < 0 ? renderColor : (renderColor & 0xFF000000) | rgb;
    }

    /** Original d6.a(bone, index): children sorted by pivot height, only the chosen one is shown. */
    private static Bone goblinSelect(Bone parent, int index) {
        java.util.List<Bone> sorted = new java.util.ArrayList<>(parent.getChildBones());
        sorted.sort(java.util.Comparator.comparingDouble(Bone::getPivotY));
        Bone chosen = null;
        for (int i = 0; i < sorted.size(); i++) {
            boolean show = i == index;
            sorted.get(i).setHidden(!show);
            if (show) {
                chosen = sorted.get(i);
            }
        }
        return chosen;
    }

    private static void goblinEar(Bone ear, int group, int sub, int accessories) {
        Bone groupBone = goblinSelect(ear, group);
        Bone subBone = groupBone == null ? null : goblinSelect(groupBone, sub);
        if (subBone == null) {
            return;
        }
        java.util.List<Bone> children = subBone.getChildBones();
        for (Bone child : children) {
            child.setHidden(true);
        }
        for (int index : com.fartypoopy.sexmod.entity.GoblinModel.subset(children.size(), accessories)) {
            if (index < children.size()) {
                children.get(index).setHidden(false);
            }
        }
    }

    private static final java.util.Set<String> BODY_BONES = java.util.Set.of("colorSpots", "neck", "head", "snout", "midSectionR",
            "midSectionL", "innerCheekLR", "innerCheekRR", "gayL", "gayR", "legR", "legL", "shinL", "toesL", "kneeL", "curvesL",
            "shinR", "toesR", "kneeR", "curvesR", "sideL", "sideR", "hip", "torsoL", "torsoR", "armR", "lowerArmR", "ellbowR",
            "armL", "lowerArmL", "ellbowL", "hornUL", "hornUR", "tail", "tail2", "tail3", "tail4", "tail5", "hornDL2", "hornDR2",
            "hornDR3M", "hornDL3M", "frecklesAL1", "frecklesAL2", "frecklesAR1", "frecklesAR2", "frecklesHL1", "frecklesHL2",
            "frecklesHR1", "frecklesHR2");
    private static final java.util.Set<String> SECONDARY_BONES = java.util.Set.of("boobR", "boobL", "frontNeck", "Rside", "Lside",
            "frontAndInside", "innerCheekLL", "innerCheekRL", "layer", "layer2", "down", "down2", "down3", "down4", "down5",
            "fuckhole", "hornDR3S", "hornDL3S", "assholeCoverUp", "assholeCoverUp2");

    /** Original de.a(String): body bones use the body colour, secondary bones its secondary, irises the eye colour. */
    private static int koboldTint(CompanionEntity entity, String bone, int renderColor) {
        int alpha = renderColor & 0xFF000000;
        if (BODY_BONES.contains(bone)) {
            return alpha | entity.bodyColor().mainRgb();
        }
        if (SECONDARY_BONES.contains(bone)) {
            return alpha | entity.bodyColor().secondaryRgb();
        }
        if (bone.equals("irisR") || bone.equals("irisL")) {
            return alpha | entity.eyeColor().mainRgb();
        }
        return alpha | 0xFFFFFF;
    }

    /** Original fp.hideNameTag, matched on the animation each flagged state plays. */
    private static boolean hidesNameTag(String animation) {
        // PAIZURI_* (goblin and Jenny's boobjob), NELSON_*, PICK_UP, SHOULDER_IDLE, CARRY_*, PRONE_DOGGY_*, WAVE(_IDLE),
        // SUMMON / SUMMON_WAIT (not summon_normal / _sand), CONTROLLED_FLIGHT, BOOST, GALATH_DE_SUMMON, GIVE_COIN and
        // Manglelie's THREESOME_* (double_holding)
        return animation.startsWith("animation.goblin.paizuri") || animation.startsWith("animation.jenny.paizuri")
                || animation.startsWith("animation.goblin.nelson")
                || animation.startsWith("animation.goblin.pick_up") || animation.equals("animation.goblin.shoulder_idle")
                || animation.startsWith("animation.ellie.carry") || animation.startsWith("animation.bia.prone_doggy")
                || animation.equals("animation.bia.wave") || animation.equals("animation.bia.wave_idle")
                || animation.equals("animation.jenny.wave") || animation.equals("animation.jenny.wave_idle")
                || animation.equals("animation.allie.summon") || animation.equals("animation.allie.summon_wait")
                || animation.equals("animation.galath.controlled_flight") || animation.equals("animation.galath.boost")
                || animation.equals("animation.galath.desummon") || animation.equals("animation.galath.give_coin")
                || animation.startsWith("animation.shared.double_holding");
    }

    /** Original dj: tribe members show their coloured tribe name over their head. */
    @Override
    public boolean shouldShowName(CompanionEntity entity, double distanceToCameraSq) {
        if (!entity.isPlayerForm() && entity.kind() == CompanionKind.KOBOLD && !"null".equals(entity.tribeName())) {
            return npcLabel(entity); // original dj replaces the whole label method, hideNameTag included
        }
        if (hidesNameTag(GalathMeshLayer.playing(entity))) {
            return false; // original fp.hideNameTag
        }
        if (entity.isPlayerForm()) {
            // original dm.a(EntityPlayer, em): her player's name, except for the player herself
            Player owner = FormRenderExtras.owner(entity);
            return owner != null && Minecraft.getInstance().player != null && owner != Minecraft.getInstance().player
                    && !owner.isInvisibleTo(Minecraft.getInstance().player);
        }
        return npcLabel(entity);
    }

    /**
     * Original d_.a(double, double, double) with em.t(): an NPC's name always floats over her (within 300 blocks), unless
     * her action hides it, she is a GUI preview, or her class says no: the Slime never, Ellie not while carried, Manglelie
     * not on her mother's head, Allie only during an action, a goblin only when free and tamed or in sight.
     */
    private static boolean npcLabel(CompanionEntity entity) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.level.getEntity(entity.getId()) != entity || minecraft.player == null) {
            return false;
        }
        if (minecraft.getEntityRenderDispatcher().distanceToSqr(entity) > 300.0D * 300.0D) {
            return false;
        }
        CompanionAction action = entity.action();
        return switch (entity.kind()) {
            case SLIME -> false;
            case MANGLELIE -> action != CompanionAction.MANG_RIDE;
            case ALLIE -> action != CompanionAction.NONE || entity.isInScene();
            case GOBLIN -> entity.goblinState() == com.fartypoopy.sexmod.entity.GoblinBehavior.NULL && !entity.isInScene()
                    && entity.goblinCarrier().isEmpty() && (entity.goblinTamed() || minecraft.player.hasLineOfSight(entity));
            default -> true;
        };
    }

    /** Original i() per girl: the label's height above the usual spot (her height + half a block). */
    private static float labelOffset(CompanionEntity entity) {
        return switch (entity.kind()) {
            case JENNY, BIA, LUNA -> -0.2F;
            case ELLIE -> 0.4F;
            case GOBLIN -> 0.1F;
            case KOBOLD -> 0.2F - (0.25F - entity.koboldSize());
            case GALATH -> entity.familyId() == null ? 0.5F : 1.35F;
            case ALLIE -> 1.0F;
            case BEE -> -0.1F;
            default -> 0.0F;
        };
    }

    private static net.minecraft.resources.Identifier propTextureLocation;

    private static boolean underBone(Bone bone, String first, String second) {
        for (Bone current = bone; current != null; current = current.getParent()) {
            if (current.getName().equals(first) || current.getName().equals(second)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isPartnerProp(Bone bone) {
        for (Bone current = bone; current != null; current = current.getParent()) {
            String name = current.getName();
            if (name.equals("cock") || name.equals("ballL") || name.equals("ballR")) {
                return true;
            }
            if (name.equals("steve")) {
                return false;
            }
        }
        return false;
    }

    private static net.minecraft.resources.Identifier propTexture() {
        if (propTextureLocation == null) {
            com.mojang.blaze3d.platform.NativeImage image = new com.mojang.blaze3d.platform.NativeImage(64, 64, true);
            for (int y = 0; y < 3; y++) {
                for (int x = 0; x < 7; x++) {
                    // NativeImage pixels are ABGR
                    image.setPixel(x, y, x < 4 ? 0xFFF5C7A5 : 0xFFF59DA9); // ARGB
                }
            }
            propTextureLocation = net.minecraft.resources.Identifier.fromNamespaceAndPath(
                    com.fartypoopy.sexmod.FapCraft.MOD_ID, "dynamic/partner_prop");
            Minecraft.getInstance().getTextureManager().register(
                    propTextureLocation, new net.minecraft.client.renderer.texture.DynamicTexture(() -> "sexmod partner prop", image));
        }
        return propTextureLocation;
    }

    /** Original em.ae() for the goblin: while she is lifted / thrown the steve bone wears the carrier's skin. */
    private static java.util.UUID carriedSkinId(CompanionEntity entity) {
        if (entity.kind() != CompanionKind.GOBLIN) {
            return null;
        }
        int state = entity.goblinState();
        if (state != com.fartypoopy.sexmod.entity.GoblinBehavior.PICK_UP
                && state != com.fartypoopy.sexmod.entity.GoblinBehavior.THROWING) {
            return null;
        }
        return entity.goblinCarrier().orElse(null);
    }

    /**
     * Original dh.a(f8, ...): she is not drawn while her mother is in a combined-model scene (f_.b(): hug, morning
     * blowjob), flies under a player's control (CONTROLLED_FLIGHT / BOOST), or her mother's body is shrunk below half
     * (f_.bm, the summon / dismiss scale).
     */
    private static boolean manglelieShown(CompanionEntity daughter) {
        CompanionEntity mother = ManglelieRide.mother(daughter);
        if (mother == null) {
            return true;
        }
        if (CompanionModel.combinedModel(mother)) {
            return false;
        }
        String animation = GalathMeshLayer.playing(mother);
        if (animation.equals("animation.galath.controlled_flight") || animation.equals("animation.galath.boost")) {
            return false;
        }
        return mother.galathBodyScale >= 0.5F;
    }

    static boolean motherHugging(CompanionEntity daughter) {
        java.util.UUID mother = daughter.familyId();
        if (mother == null || daughter.level() == null) {
            return false;
        }
        for (CompanionEntity candidate : daughter.level().getEntitiesOfClass(CompanionEntity.class,
                daughter.getBoundingBox().inflate(8.0D), c -> mother.equals(c.getUUID()))) {
            if (candidate.action() == com.fartypoopy.sexmod.entity.CompanionAction.GALATH_HUG_MANG) {
                return true;
            }
        }
        return false;
    }

    static PlayerSkin partnerSkin(CompanionEntity entity) {
        var carried = carriedSkinId(entity);
        Minecraft minecraft = Minecraft.getInstance();
        var partnerId = carried != null ? carried : entity.scenePartnerId()
                .orElse(minecraft.player != null ? minecraft.player.getUUID() : entity.getUUID()); // d_.d(): else the local player
        var connection = minecraft.getConnection();
        PlayerInfo playerInfo = connection == null ? null : connection.getPlayerInfo(partnerId);
        return playerInfo == null ? DefaultPlayerSkin.get(partnerId) : playerInfo.getSkin();
    }

}
