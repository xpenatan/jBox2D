package com.github.xpenatan.box2d.sample.gdx;

import com.github.xpenatan.box2d.gdx.gl.GdxGlDebugRenderer;
import com.github.xpenatan.box2d.B2AABB;
import com.github.xpenatan.box2d.B2Rot;
import com.github.xpenatan.box2d.B2Transform;
import com.github.xpenatan.box2d.B2Vec2;
import com.github.xpenatan.box2d.sample.shared.Box2DSampleDraw;

/** Adapts the reusable libGDX debug renderer to the shared sample drawing interface. */
public final class GdxSampleDrawRenderer extends GdxGlDebugRenderer implements Box2DSampleDraw {
    public void setDrawingBounds(float lowerX, float lowerY, float upperX, float upperY) {
        B2Vec2 lower = new B2Vec2(lowerX, lowerY);
        B2Vec2 upper = new B2Vec2(upperX, upperY);
        B2AABB bounds = new B2AABB(lower, upper);
        SetDrawingBounds(bounds);
        bounds.dispose();
        upper.dispose();
        lower.dispose();
    }

    @Override public void segment(float x1, float y1, float x2, float y2, int rgba) {
        super.segment(x1, y1, x2, y2, rgba >>> 8);
    }

    @Override public void point(float x, float y, float size, int rgba) {
        super.point(x, y, size, rgba >>> 8);
    }

    @Override public void circle(float x, float y, float radius, int rgba) {
        super.circle(x, y, radius, rgba >>> 8);
    }

    @Override public void solidCircle(float x, float y, float radius, float axisX, float axisY, int rgba) {
        super.solidCircle(x, y, radius, axisX, axisY, rgba >>> 8);
    }

    @Override public void solidCapsule(float x1, float y1, float x2, float y2, float radius, int rgba) {
        super.solidCapsule(x1, y1, x2, y2, radius, rgba >>> 8);
    }

    @Override public void solidPolygon(float[] vertices, int count, float radius, int rgba) {
        super.solidPolygon(vertices, count, radius, rgba >>> 8);
    }

    @Override public void worldText(float x, float y, String text, int rgba) {
        super.worldText(x, y, text, rgba >>> 8);
    }

    @Override public void screenText(float x, float y, String text, int rgba) {
        super.screenText(x, y, text, rgba >>> 8);
    }

    @Override
    protected void DrawTransform(B2Transform transform) {
        B2Vec2 position = transform.GetPosition();
        B2Rot rotation = transform.GetRotation();
        float x = position.GetX(), y = position.GetY();
        float c = rotation.GetCosine(), s = rotation.GetSine();
        super.segment(x, y, x + 0.2f * c, y + 0.2f * s, 0xFF0000);
        super.segment(x, y, x - 0.2f * s, y + 0.2f * c, 0x00FF00);
    }
}
