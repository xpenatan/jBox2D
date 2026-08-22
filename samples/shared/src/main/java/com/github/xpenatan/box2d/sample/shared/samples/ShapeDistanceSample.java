package com.github.xpenatan.box2d.sample.shared.samples;

import com.github.xpenatan.box2d.B2Collision;
import com.github.xpenatan.box2d.B2DistanceInput;
import com.github.xpenatan.box2d.B2DistanceOutput;
import com.github.xpenatan.box2d.B2ShapeProxy;
import com.github.xpenatan.box2d.B2ShapeDistanceResult;
import com.github.xpenatan.box2d.B2SimplexCache;
import com.github.xpenatan.box2d.B2Transform;
import com.github.xpenatan.box2d.B2Vec2;
import com.github.xpenatan.box2d.sample.shared.Box2DSampleControl;
import com.github.xpenatan.box2d.sample.shared.Box2DSampleDraw;
import java.util.Arrays;
import java.util.List;

/** Java port of Box2D 3.1.1's Collision / Shape Distance sample. */
public final class ShapeDistanceSample extends AbstractBox2DSample {
    private B2ShapeProxy proxyA = own(CollisionSampleSupport.makeProxy(CollisionSampleSupport.BOX, 0.0f));
    private B2ShapeProxy proxyB = own(CollisionSampleSupport.makeProxy(CollisionSampleSupport.BOX, 0.0f));
    private final B2SimplexCache cache = own(new B2SimplexCache());
    private int typeA = CollisionSampleSupport.BOX;
    private int typeB = CollisionSampleSupport.BOX;
    private float radiusA;
    private float radiusB;
    private float x;
    private float y;
    private float angle;
    private float pointAX;
    private float pointAY;
    private float pointBX;
    private float pointBY;
    private float normalX;
    private float normalY;
    private float distance;
    private int iterations;
    private final float[] simplexAX = new float[3];
    private final float[] simplexAY = new float[3];
    private final float[] simplexBX = new float[3];
    private final float[] simplexBY = new float[3];
    private final float[] simplexWeight = new float[3];
    private int simplexCount;
    private int simplexIndex;
    private int simplexVertexCount;
    private boolean showIndices;
    private boolean useCache;
    private boolean drawSimplex;
    private boolean dragging;
    private boolean rotating;
    private float startX;
    private float startY;
    private float baseX;
    private float baseY;
    private float baseAngle;

    public ShapeDistanceSample() {
        super(1, 0.0f, 0.0f);
    }

    @Override
    protected void beforeStep(float deltaSeconds) {
        proxyA.SetRadius(radiusA);
        proxyB.SetRadius(radiusB);
        if(!useCache) cache.Clear();
        B2DistanceInput input = new B2DistanceInput();
        B2Transform identity = CollisionSampleSupport.transform(0.0f, 0.0f, 0.0f);
        B2Transform transform = CollisionSampleSupport.transform(x, y, angle);
        input.SetProxyA(proxyA);
        input.SetProxyB(proxyB);
        input.SetTransformA(identity);
        input.SetTransformB(transform);
        input.SetUseRadii(true);
        B2ShapeDistanceResult result = B2Collision.ShapeDistanceWithSimplexes(input, cache, 20);
        B2DistanceOutput output = result.GetOutput();
        simplexCount = result.GetSimplexCount();
        simplexIndex = Math.max(0, Math.min(simplexIndex, Math.max(0, simplexCount - 1)));
        simplexVertexCount = simplexCount > 0 ? result.GetSimplexVertexCount(simplexIndex) : 0;
        for(int i = 0; i < simplexVertexCount; i++) {
            B2Vec2 simplexA = result.GetSimplexPointA(simplexIndex, i);
            B2Vec2 simplexB = result.GetSimplexPointB(simplexIndex, i);
            simplexAX[i] = simplexA.GetX(); simplexAY[i] = simplexA.GetY();
            simplexBX[i] = simplexB.GetX(); simplexBY[i] = simplexB.GetY();
            simplexWeight[i] = result.GetSimplexWeight(simplexIndex, i);
            release(simplexB, simplexA);
        }
        B2Vec2 a = output.GetPointA();
        B2Vec2 b = output.GetPointB();
        B2Vec2 normal = output.GetNormal();
        pointAX = a.GetX(); pointAY = a.GetY();
        pointBX = b.GetX(); pointBY = b.GetY();
        normalX = normal.GetX(); normalY = normal.GetY();
        distance = output.GetDistance();
        iterations = output.GetIterations();
        release(normal, b, a, output, result, transform, identity, input);
    }

    @Override
    public void mouseDown(float px, float py, int button, int modifiers) {
        if(button != 0) return;
        startX = px; startY = py;
        if(modifiers == 0 && !rotating) { dragging = true; baseX = x; baseY = y; }
        else if(modifiers == 1 && !dragging) { rotating = true; baseAngle = angle; }
    }

    @Override public void mouseMove(float px, float py) {
        if(dragging) { x = baseX + 0.5f * (px - startX); y = baseY + 0.5f * (py - startY); }
        else if(rotating) angle = CollisionSampleSupport.clamp(baseAngle + px - startX, -PI, PI);
    }

    @Override public void mouseUp(float x, float y, int button) { dragging = false; rotating = false; }

    @Override
    public void draw(Box2DSampleDraw draw) {
        CollisionSampleSupport.drawProxy(draw, proxyA, 0.0f, 0.0f, 0.0f, 0x00FFFFFF, showIndices);
        CollisionSampleSupport.drawProxy(draw, proxyB, x, y, angle, 0xFFE4C4FF, showIndices);
        if(drawSimplex && simplexCount > 0) {
            if(simplexIndex > 0 && simplexVertexCount > 0) {
                float witnessAX = simplexAX[0], witnessAY = simplexAY[0];
                float witnessBX = simplexBX[0], witnessBY = simplexBY[0];
                if(simplexVertexCount > 1) {
                    witnessAX = witnessAY = witnessBX = witnessBY = 0.0f;
                    for(int i = 0; i < simplexVertexCount; i++) {
                        witnessAX += simplexWeight[i] * simplexAX[i];
                        witnessAY += simplexWeight[i] * simplexAY[i];
                        witnessBX += simplexWeight[i] * simplexBX[i];
                        witnessBY += simplexWeight[i] * simplexBY[i];
                    }
                    if(simplexVertexCount == 3) {
                        witnessBX = witnessAX;
                        witnessBY = witnessAY;
                    }
                }
                draw.segment(witnessAX, witnessAY, witnessBX, witnessBY, 0xFFFFFFFF);
                draw.point(witnessAX, witnessAY, 10.0f, 0xFFFFFFFF);
                draw.point(witnessBX, witnessBY, 10.0f, 0xFFFFFFFF);
            }
            int[] colors = {0xFF0000FF, 0x00FF00FF, 0x0000FFFF};
            for(int i = 0; i < simplexVertexCount; i++) {
                draw.point(simplexAX[i], simplexAY[i], 10.0f, colors[i]);
                draw.point(simplexBX[i], simplexBY[i], 10.0f, colors[i]);
            }
        }
        else {
            draw.segment(pointAX, pointAY, pointBX, pointBY, 0x696969FF);
            draw.point(pointAX, pointAY, 10.0f, 0xFFFFFFFF);
            draw.point(pointBX, pointBY, 10.0f, 0xFFFFFFFF);
            draw.segment(pointAX, pointAY, pointAX + 0.5f * normalX, pointAY + 0.5f * normalY, 0xFFFF00FF);
        }
    }

    @Override
    public List<Box2DSampleControl> controls() {
        return Arrays.asList(
                Box2DSampleControl.combo("shape A", CollisionSampleSupport.SHAPE_NAMES, () -> typeA, this::setTypeA),
                Box2DSampleControl.slider("radius A", 0.0f, 0.5f, 0.01f, () -> radiusA, v -> radiusA = v),
                Box2DSampleControl.combo("shape B", CollisionSampleSupport.SHAPE_NAMES, () -> typeB, this::setTypeB),
                Box2DSampleControl.slider("radius B", 0.0f, 0.5f, 0.01f, () -> radiusB, v -> radiusB = v),
                Box2DSampleControl.slider("x offset", -2.0f, 2.0f, 0.01f, () -> x, v -> x = v),
                Box2DSampleControl.slider("y offset", -2.0f, 2.0f, 0.01f, () -> y, v -> y = v),
                Box2DSampleControl.slider("angle", -PI, PI, 0.01f, () -> angle, v -> angle = v),
                Box2DSampleControl.checkbox("show indices", () -> showIndices ? 1 : 0, v -> showIndices = v != 0),
                Box2DSampleControl.checkbox("use cache", () -> useCache ? 1 : 0, v -> useCache = v != 0),
                Box2DSampleControl.checkbox("draw simplex", () -> drawSimplex ? 1 : 0, v -> {
                    drawSimplex = v != 0; simplexIndex = 0;
                }),
                Box2DSampleControl.slider("index", 0.0f, 19.0f, 1.0f, () -> simplexIndex,
                        v -> simplexIndex = Math.max(0, Math.min((int)v, Math.max(0, simplexCount - 1)))),
                Box2DSampleControl.dynamicText(() -> String.format("distance = %.2f, iterations = %d",
                        distance, iterations)),
                Box2DSampleControl.dynamicText(this::cacheText),
                Box2DSampleControl.text("mouse 1: drag; shift + mouse 1: rotate"));
    }

    private String cacheText() {
        int count = cache.GetCount();
        if(count == 1) return String.format("cache = {%d}, {%d}", cache.GetIndexA(0), cache.GetIndexB(0));
        if(count == 2) return String.format("cache = {%d, %d}, {%d, %d}",
                cache.GetIndexA(0), cache.GetIndexA(1), cache.GetIndexB(0), cache.GetIndexB(1));
        if(count == 3) return String.format("cache = {%d, %d, %d}, {%d, %d, %d}",
                cache.GetIndexA(0), cache.GetIndexA(1), cache.GetIndexA(2),
                cache.GetIndexB(0), cache.GetIndexB(1), cache.GetIndexB(2));
        return "cache = {}";
    }

    private void setTypeA(float value) {
        typeA = (int)value;
        release(proxyA);
        proxyA = own(CollisionSampleSupport.makeProxy(typeA, radiusA));
        cache.Clear();
    }

    private void setTypeB(float value) {
        typeB = (int)value;
        release(proxyB);
        proxyB = own(CollisionSampleSupport.makeProxy(typeB, radiusB));
        cache.Clear();
    }
}
