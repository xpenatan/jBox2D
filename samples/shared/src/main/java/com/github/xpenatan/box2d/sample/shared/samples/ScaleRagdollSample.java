package com.github.xpenatan.box2d.sample.shared.samples;

import com.github.xpenatan.box2d.B2Body;
import com.github.xpenatan.box2d.B2Shape;
import com.github.xpenatan.box2d.sample.shared.Box2DSampleControl;
import java.util.Collections;
import java.util.List;

/** Java port of Box2D 3.1.1's Joints / Scale Ragdoll sample. */
public final class ScaleRagdollSample extends AbstractBox2DSample {
    private final HumanRagdoll human;
    private float scale = 1.0f;

    public ScaleRagdollSample() {
        B2Body ground = createStaticBody(0.0f, 0.0f, 0.0f);
        B2Shape groundShape = addOffsetBoxShape(
                ground, 20.0f, 1.0f, 0.0f, -1.0f, 0.0f, 1.0f, 0.6f, 0.0f, 0.0f);
        discardHandle(groundShape);
        human = new HumanRagdoll(this, 0, 5, scale, .03f, 1, .5f);
        human.applyRandomAngularImpulse(10.0f);
    }

    @Override public List<Box2DSampleControl> controls() {
        return Collections.singletonList(Box2DSampleControl.slider("Scale", .1f, 10, .01f, () -> scale,
                value -> { scale = value; human.setScale(value); }));
    }
}
