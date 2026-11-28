package com.fartypoopy.sexmod.client.geo;

import org.joml.Matrix4f;
import org.joml.Vector3d;
import software.bernie.geckolib.animation.state.BoneSnapshot;
import software.bernie.geckolib.cache.model.GeoBone;
import software.bernie.geckolib.cache.model.cuboid.CuboidGeoBone;
import software.bernie.geckolib.cache.model.cuboid.GeoCube;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * A bone as GeckoLib 5.1 had it: rotations are absolute (the model file's base rotation included), hiding a bone hides its
 * children, and the matrices are those of the frame the entity was last drawn in. Changes go to GeckoLib 5.4's snapshot
 * of the bone for the current pass.
 */
public final class Bone {
    private final GeoBone geo;
    private final BonePass pass;

    Bone(GeoBone geo, BonePass pass) {
        this.geo = geo;
        this.pass = pass;
    }

    public GeoBone geo() {
        return this.geo;
    }

    public String getName() {
        return this.geo.name();
    }

    @Nullable
    public Bone getParent() {
        return this.geo.parent() == null ? null : this.pass.wrap(this.geo.parent());
    }

    public List<Bone> getChildBones() {
        List<Bone> children = new ArrayList<>(this.geo.children().length);
        for (GeoBone child : this.geo.children()) {
            children.add(this.pass.wrap(child));
        }
        return children;
    }

    public GeoCube[] getCubes() {
        return this.geo instanceof CuboidGeoBone cuboid ? cuboid.cubes : new GeoCube[0];
    }

    public float getPivotX() {
        return this.pass.pivot(this.geo).x;
    }

    public float getPivotY() {
        return this.pass.pivot(this.geo).y;
    }

    public float getPivotZ() {
        return this.pass.pivot(this.geo).z;
    }

    /** Moves the pivot for this pass; the walk that draws her uses it. */
    public void setPivotX(float value) {
        this.pass.movePivot(this.geo, value, null, null);
    }

    public void setPivotY(float value) {
        this.pass.movePivot(this.geo, null, value, null);
    }

    public void setPivotZ(float value) {
        this.pass.movePivot(this.geo, null, null, value);
    }

    private float snap(java.util.function.ToDoubleFunction<BoneSnapshot> value, float fallback) {
        BoneSnapshot snapshot = this.pass.read(this.geo);
        return snapshot == null ? fallback : (float) value.applyAsDouble(snapshot);
    }

    public float getRotX() {
        return this.geo.baseRotX() + snap(BoneSnapshot::getRotX, 0.0F);
    }

    public float getRotY() {
        return this.geo.baseRotY() + snap(BoneSnapshot::getRotY, 0.0F);
    }

    public float getRotZ() {
        return this.geo.baseRotZ() + snap(BoneSnapshot::getRotZ, 0.0F);
    }

    public void setRotX(float value) {
        this.pass.write(this.geo).setRotX(value - this.geo.baseRotX());
    }

    public void setRotY(float value) {
        this.pass.write(this.geo).setRotY(value - this.geo.baseRotY());
    }

    public void setRotZ(float value) {
        this.pass.write(this.geo).setRotZ(value - this.geo.baseRotZ());
    }

    public float getPosX() {
        return snap(BoneSnapshot::getTranslateX, 0.0F);
    }

    public float getPosY() {
        return snap(BoneSnapshot::getTranslateY, 0.0F);
    }

    public float getPosZ() {
        return snap(BoneSnapshot::getTranslateZ, 0.0F);
    }

    public void setPosX(float value) {
        this.pass.write(this.geo).setTranslateX(value);
    }

    public void setPosY(float value) {
        this.pass.write(this.geo).setTranslateY(value);
    }

    public void setPosZ(float value) {
        this.pass.write(this.geo).setTranslateZ(value);
    }

    public float getScaleX() {
        return snap(BoneSnapshot::getScaleX, 1.0F);
    }

    public float getScaleY() {
        return snap(BoneSnapshot::getScaleY, 1.0F);
    }

    public float getScaleZ() {
        return snap(BoneSnapshot::getScaleZ, 1.0F);
    }

    public void setScaleX(float value) {
        this.pass.write(this.geo).setScaleX(value);
    }

    public void setScaleY(float value) {
        this.pass.write(this.geo).setScaleY(value);
    }

    public void setScaleZ(float value) {
        this.pass.write(this.geo).setScaleZ(value);
    }

    public boolean isHidden() {
        BoneSnapshot snapshot = this.pass.read(this.geo);
        if (snapshot == null) {
            BonePass.Track track = this.pass.track(this.geo);
            return track != null && track.hidden(); // after the walk (the layers): as it was drawn
        }
        return snapshot.isHidden();
    }

    public boolean isHidingChildren() {
        BoneSnapshot snapshot = this.pass.read(this.geo);
        return snapshot != null && snapshot.areChildrenHidden();
    }

    /** As in GeckoLib 5.1: hiding a bone hides its children too. */
    public void setHidden(boolean hidden) {
        BoneSnapshot snapshot = this.pass.write(this.geo);
        snapshot.skipRender(hidden);
        snapshot.skipChildrenRender(hidden);
    }

    public void setChildrenHidden(boolean hidden) {
        this.pass.write(this.geo).skipChildrenRender(hidden);
    }

    /** Every bone's matrices are kept; there is nothing to switch on any more. */
    public void setTrackingMatrices(boolean track) {
    }

    public boolean isTrackingMatrices() {
        return true;
    }

    private Matrix4f matrix(java.util.function.Function<BonePass.Track, Matrix4f> which) {
        BonePass.Track track = this.pass.track(this.geo);
        return track == null ? new Matrix4f() : new Matrix4f(which.apply(track));
    }

    /** The bone at its pivot, relative to the model's own frame (after her yaw and scale). */
    public Matrix4f getModelSpaceMatrix() {
        return matrix(BonePass.Track::model);
    }

    /** The bone at its pivot, relative to the entity's position. */
    public Matrix4f getLocalSpaceMatrix() {
        return matrix(BonePass.Track::local);
    }

    public Matrix4f getWorldSpaceMatrix() {
        return matrix(BonePass.Track::world);
    }

    public Vector3d getLocalPosition() {
        org.joml.Vector3f t = getLocalSpaceMatrix().getTranslation(new org.joml.Vector3f());
        return new Vector3d(t.x, t.y, t.z);
    }

    public Vector3d getWorldPosition() {
        org.joml.Vector3f t = getWorldSpaceMatrix().getTranslation(new org.joml.Vector3f());
        return new Vector3d(t.x, t.y, t.z);
    }

    public Vector3d getModelPosition() {
        org.joml.Vector3f position = getModelSpaceMatrix().getTranslation(new org.joml.Vector3f());
        return new Vector3d(-position.x * 16.0D, position.y * 16.0D, position.z * 16.0D);
    }

    public boolean tracked() {
        return this.pass.track(this.geo) != null;
    }
}
