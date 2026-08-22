package com.github.xpenatan.box2d.sample.fdx;

import io.github.libfdx.physics.box2d.FdxDebugRenderer;
import com.github.xpenatan.box2d.B2AABB;
import com.github.xpenatan.box2d.B2Rot;
import com.github.xpenatan.box2d.B2Transform;
import com.github.xpenatan.box2d.B2Vec2;
import com.github.xpenatan.box2d.sample.shared.Box2DSampleDraw;
import io.github.libfdx.graphics.GraphicsContext;

/** Adapts the reusable libfdx debug renderer to the shared sample drawing interface. */
public final class FdxSampleDrawRenderer extends FdxDebugRenderer implements Box2DSampleDraw {

    public FdxSampleDrawRenderer(GraphicsContext graphics) {
        super(graphics);
    }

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
        int color = rgba >>> 8;
        super.circle(x, y, radius, color);
        super.segment(x, y, x + radius * axisX, y + radius * axisY, color);
    }

    @Override public void solidCapsule(float x1, float y1, float x2, float y2, float radius, int rgba) {
        int color = rgba >>> 8;
        float dx = x2 - x1, dy = y2 - y1;
        float length = (float)Math.sqrt(dx * dx + dy * dy);
        if(length < 0.0001f) {
            super.circle(x1, y1, radius, color);
            return;
        }
        float nx = -dy * radius / length, ny = dx * radius / length;
        super.segment(x1 + nx, y1 + ny, x2 + nx, y2 + ny, color);
        super.segment(x1 - nx, y1 - ny, x2 - nx, y2 - ny, color);
        super.circle(x1, y1, radius, color);
        super.circle(x2, y2, radius, color);
    }

    @Override public void solidPolygon(float[] vertices, int count, float radius, int rgba) {
        if(vertices == null || count < 2 || vertices.length < 2 * count) return;
        int color = rgba >>> 8;
        for(int i = 0; i < count; i++) {
            int next = (i + 1) % count;
            super.segment(vertices[2 * i], vertices[2 * i + 1],
                    vertices[2 * next], vertices[2 * next + 1], color);
        }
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
