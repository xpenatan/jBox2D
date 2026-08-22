package com.github.xpenatan.box2d.sample.shared;

/**
 * Platform-neutral drawing hooks used by samples for diagnostics beyond world debug drawing.
 * Colors use RGBA8888; renderers convert them to Box2D's 24-bit {@code b2HexColor} internally.
 */
public interface Box2DSampleDraw {
    void segment(float x1, float y1, float x2, float y2, int color);

    void point(float x, float y, float size, int color);

    void circle(float x, float y, float radius, int color);

    void solidCircle(float x, float y, float radius, float axisX, float axisY, int color);

    void solidCapsule(float x1, float y1, float x2, float y2, float radius, int color);

    void solidPolygon(float[] vertices, int count, float radius, int color);

    void worldText(float x, float y, String text, int color);

    void screenText(float x, float y, String text, int color);
}
