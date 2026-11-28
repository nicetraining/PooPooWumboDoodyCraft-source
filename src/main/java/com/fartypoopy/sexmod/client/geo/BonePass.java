package com.fartypoopy.sexmod.client.geo;

import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import software.bernie.geckolib.animation.state.BoneSnapshot;
import software.bernie.geckolib.cache.model.BakedGeoModel;
import software.bernie.geckolib.cache.model.GeoBone;
import software.bernie.geckolib.renderer.base.BoneSnapshots;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * One entity's model for one frame. GeckoLib 5.4 keeps a bone's pose in a snapshot that lives for one render pass; this
 * gives the mod's code the mutable bones it was written against (GeckoLib 5.1): absolute rotations, positions, hiding,
 * and the bone matrices of the last drawn frame.
 */
public final class BonePass {
    /** The pass each entity was last drawn with: its bone matrices answer position queries between frames. */
    private static final Map<Integer, BonePass> LAST = new ConcurrentHashMap<>();

    private final BakedGeoModel model;
    private final Map<GeoBone, Bone> wrappers = new IdentityHashMap<>();
    final Map<GeoBone, Track> tracks = new IdentityHashMap<>();
    /** While the bone updaters run: GeckoLib's snapshots, which last the whole pass. */
    @Nullable
    private BoneSnapshots snapshots;
    /** While a pose walk runs: snapshots made for bones the animations left alone, removed again afterwards. */
    private final List<BoneSnapshot> temporary = new ArrayList<>();

    public BonePass(BakedGeoModel model) {
        this.model = model;
    }

    public BakedGeoModel model() {
        return this.model;
    }

    @Nullable
    public static BonePass last(int entityId) {
        return LAST.get(entityId);
    }

    public void publish(int entityId) {
        if (LAST.size() > 512) {
            LAST.clear();
        }
        LAST.put(entityId, this);
    }

    public Bone wrap(GeoBone bone) {
        return this.wrappers.computeIfAbsent(bone, b -> new Bone(b, this));
    }

    @Nullable
    public Bone get(String name) {
        return this.model.getBone(name).map(this::wrap).orElse(null);
    }

    /** Every bone of the model, parents before children (GeckoLib 5.1's getRegisteredBones). */
    public List<Bone> all() {
        List<Bone> bones = new ArrayList<>();
        for (GeoBone root : this.model.topLevelBones()) {
            collect(root, bones);
        }
        return bones;
    }

    private void collect(GeoBone bone, List<Bone> into) {
        into.add(wrap(bone));
        for (GeoBone child : bone.children()) {
            collect(child, into);
        }
    }

    /** Bone changes made from here on are kept for the whole pass (a GeckoLib bone updater). */
    public void beginUpdate(BoneSnapshots snapshots) {
        this.snapshots = snapshots;
    }

    public void endUpdate() {
        this.snapshots = null;
    }

    /** Ends a pose walk: the snapshots it had to make go again. */
    public void endWalk() {
        for (BoneSnapshot snapshot : this.temporary) {
            snapshot.cleanup();
        }
        this.temporary.clear();
    }

    @Nullable
    BoneSnapshot read(GeoBone bone) {
        return this.snapshots != null ? this.snapshots.get(bone) : bone.frameSnapshot;
    }

    BoneSnapshot write(GeoBone bone) {
        if (this.snapshots != null) {
            return this.snapshots.get(bone);
        }
        if (bone.frameSnapshot == null) {
            BoneSnapshot snapshot = BoneSnapshot.create(bone);
            snapshot.apply();
            this.temporary.add(snapshot);
        }
        return bone.frameSnapshot;
    }

    /** Where the walk found a bone (at its pivot), in the frames GeckoLib 5.1 tracked. */
    public void track(GeoBone bone, Matrix4f pose, Matrix4f entityFrame, Matrix4f modelFrame, @Nullable Vec3 entityPosition,
                      boolean hidden) {
        Matrix4f local = new Matrix4f(entityFrame).invert().mul(pose);
        Matrix4f modelSpace = new Matrix4f(modelFrame).invert().mul(pose);
        Matrix4f world = new Matrix4f(local);
        if (entityPosition != null) {
            world.translateLocal((float) entityPosition.x, (float) entityPosition.y, (float) entityPosition.z);
        }
        this.tracks.put(bone, new Track(local, modelSpace, world, hidden));
    }

    @Nullable
    Track track(GeoBone bone) {
        return this.tracks.get(bone);
    }

    public record Track(Matrix4f local, Matrix4f model, Matrix4f world, boolean hidden) {
    }

    /** Pivots moved for this pass (GeckoLib 5.1 bones could move theirs; 5.4 ones cannot). */
    private final Map<GeoBone, org.joml.Vector3f> pivots = new IdentityHashMap<>();

    void movePivot(GeoBone bone, @Nullable Float x, @Nullable Float y, @Nullable Float z) {
        org.joml.Vector3f pivot = this.pivots.computeIfAbsent(bone, b -> new org.joml.Vector3f(b.pivotX(), b.pivotY(), b.pivotZ()));
        if (x != null) {
            pivot.x = x;
        }
        if (y != null) {
            pivot.y = y;
        }
        if (z != null) {
            pivot.z = z;
        }
    }

    /** The bone's pivot this pass (pixels). */
    public org.joml.Vector3f pivot(GeoBone bone) {
        org.joml.Vector3f moved = this.pivots.get(bone);
        return moved != null ? moved : new org.joml.Vector3f(bone.pivotX(), bone.pivotY(), bone.pivotZ());
    }
}
