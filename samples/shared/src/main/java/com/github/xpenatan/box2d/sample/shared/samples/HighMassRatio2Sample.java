package com.github.xpenatan.box2d.sample.shared.samples;

import com.github.xpenatan.box2d.B2Body;
import com.github.xpenatan.box2d.B2Shape;

/** Java port of Box2D 3.1.1's Robustness / HighMassRatio2 sample. */
public final class HighMassRatio2Sample extends AbstractBox2DSample {
    public HighMassRatio2Sample() {
        B2Body ground = createStaticBody(0.0f, 0.0f, 0.0f);
        B2Shape groundShape = addOffsetBoxShape(
                ground, 50.0f, 1.0f, 0.0f, -1.0f, 0.0f, 1.0f, 0.6f, 0.0f, 0.0f);
        discardHandle(groundShape);
        addDynamicBox(-9.0f, 0.5f, 0.5f, 0.5f);
        addDynamicBox(9.0f, 0.5f, 0.5f, 0.5f);
        addDynamicBox(0.0f, 26.0f, 10.0f, 10.0f);
    }
}
