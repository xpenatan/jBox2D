package com.github.xpenatan.box2d.sample.shared.samples;

import com.github.xpenatan.box2d.B2Body;
import com.github.xpenatan.box2d.B2Joint;
import com.github.xpenatan.box2d.B2Polygon;
import com.github.xpenatan.box2d.B2PrismaticJointDef;
import com.github.xpenatan.box2d.B2RevoluteJointDef;
import com.github.xpenatan.box2d.B2Rot;
import com.github.xpenatan.box2d.B2Shape;
import com.github.xpenatan.box2d.B2ShapeDef;
import com.github.xpenatan.box2d.B2SurfaceMaterial;
import com.github.xpenatan.box2d.B2Vec2;
import com.github.xpenatan.box2d.sample.shared.Box2DSampleControl;
import java.util.Arrays;
import java.util.List;

/** Java port of Box2D 3.1.1's Joints / Gear Lift sample. */
public final class GearLiftSample extends AbstractBox2DSample {
    private static final String GROUND_PATH =
            "m 63.500002,201.08333 103.187498,0 1e-5,-37.04166 h -2.64584 l 0,34.39583 h -42.33333 "
            + "v -2.64583 l -2.64584,-1e-5 v -2.64583 h -2.64583 v -2.64584 h -2.64584 v -2.64583 "
            + "H 111.125 v -2.64583 h -2.64583 v -2.64583 h -2.64583 v -2.64584 l -2.64584,1e-5 "
            + "v -2.64583 l -2.64583,-1e-5 V 174.625 h -2.645834 v -2.64584 l -2.645833,1e-5 "
            + "v -2.64584 H 92.60417 v -2.64583 h -2.645834 v -2.64583 l -26.458334,0 0,37.04166";
    private final B2Joint driver;
    private float motorTorque = 80.0f;
    private float motorSpeed;
    private boolean enableMotor = true;
    private boolean left;
    private boolean right;

    public GearLiftSample() {
        B2Body ground = createStaticBody(0, 0, 0);
        B2SurfaceMaterial groundMaterial = new B2SurfaceMaterial();
        groundMaterial.SetFriction(.6f);
        groundMaterial.SetCustomColor(0x8FBC8F);
        addChain(ground, SampleSvgPath.parse(GROUND_PATH, -120.0f, -200.0f, 0.2f), true,
                new B2SurfaceMaterial[] {groundMaterial});
        release(groundMaterial);
        B2Body gear1 = createGear(-4.25f, 9.75f, 1.0f, 1.06f, .09f, .06f, .03f);
        B2RevoluteJointDef driverDef = revoluteAt(ground, gear1, -4.25f, 9.75f);
        driverDef.SetEnableMotor(enableMotor); driverDef.SetMaxMotorTorque(motorTorque); driverDef.SetMotorSpeed(motorSpeed);
        driver = createRevoluteJoint(driverDef); release(driverDef);

        B2Body gear2 = createGear(-2.25f, 10.75f, 1.0f, 1.09f, .09f, .06f, .03f);
        B2RevoluteJointDef followerDef = revoluteAt(ground, gear2, -2.25f, 10.75f);
        followerDef.SetEnableMotor(true); followerDef.SetMaxMotorTorque(.5f);
        followerDef.SetReferenceAngle(.25f * PI); followerDef.SetLowerAngle(-.3f * PI);
        followerDef.SetUpperAngle(.8f * PI); followerDef.SetEnableLimit(true);
        createRevoluteJoint(followerDef); release(followerDef);

        float linkX = -1.04f, linkY = 10.68f, halfLength = .07f;
        B2Body previous = gear2;
        for(int i = 0; i < 40; i++) {
            B2Body link = createDynamicBody(linkX, linkY, 0);
            B2Shape linkShape = addCapsuleShape(link, 0, -halfLength, 0, halfLength, .05f, 2, .6f, 0, 0);
            setCustomColor(linkShape, 0xB0C4DE);
            B2RevoluteJointDef def = revoluteAt(previous, link, linkX, linkY + halfLength);
            def.SetEnableMotor(true); def.SetMaxMotorTorque(.05f); createRevoluteJoint(def); release(def);
            previous = link; linkY -= 2 * halfLength;
        }
        float doorY = 3.65f;
        B2Body door = createDynamicBody(linkX, doorY, 0.0f);
        B2Shape doorShape = addBoxShape(door, .15f, 1.5f, 1, .1f, 0, 0);
        setCustomColor(doorShape, 0x008B8B);
        B2RevoluteJointDef doorLink = revoluteAt(previous, door, linkX, doorY + 1.5f);
        doorLink.SetEnableMotor(true); doorLink.SetMaxMotorTorque(.05f); createRevoluteJoint(doorLink); release(doorLink);
        B2PrismaticJointDef slider = new B2PrismaticJointDef();
        B2Vec2 world = vector(linkX, doorY), la = ground.GetLocalPoint(world), lb = vector(0, 0), axis = vector(0, 1);
        slider.SetBodyIdA(ground.GetId()); slider.SetBodyIdB(door.GetId()); slider.SetLocalAnchorA(la); slider.SetLocalAnchorB(lb);
        slider.SetLocalAxisA(axis); slider.SetMaxMotorForce(.2f); slider.SetEnableMotor(true); slider.SetCollideConnected(true);
        createPrismaticJoint(slider); release(axis, lb, la, world, slider);

        B2ShapeDef particleShapeDef = shapeDef(1.0f, 0.6f, 0.0f, 0.3f);
        int[] colors = {0x808080, 0xDCDCDC, 0xD3D3D3, 0x778899, 0xA9A9A9};
        float py = 4.25f;
        for(int i = 0; i < 20; i++) {
            float px = -3.15f;
            for(int j = 0; j < 10; j++) {
                B2Body particle = createDynamicBody(px, py, 0.0f);
                B2Polygon polygon = randomPolygon(0.1f);
                polygon.SetRadius(randomFloat(0.01f, 0.02f));
                B2SurfaceMaterial material = particleShapeDef.GetMaterial();
                material.SetCustomColor(colors[randomInt(0, 4)]);
                particleShapeDef.SetMaterial(material);
                createPolygonShape(particle, particleShapeDef, polygon);
                release(material, polygon);
                px += 0.2f;
            }
            py += 0.2f;
        }
        release(particleShapeDef);
    }

    private B2Body createGear(float x, float y, float radius, float toothCenterRadius, float toothHalfWidth,
            float toothHalfHeight, float toothRadius) {
        B2Body body = createDynamicBody(x, y, 0);
        B2Shape circleShape = addCircleShape(body, 0, 0, radius, 1, .1f, 0, 0);
        setCustomColor(circleShape, 0x8B4513);
        B2ShapeDef def = shapeDef(1, .1f, 0, 0);
        B2Rot rotation = new B2Rot();
        B2Rot deltaRotation = new B2Rot(2.0f * PI / 16.0f);
        B2Vec2 baseCenter = vector(toothCenterRadius, 0.0f);
        for(int i = 0; i < 16; i++) {
            B2Vec2 center = rotation.RotateVector(baseCenter);
            B2Polygon tooth = B2Polygon.CreateOffsetRoundedBox(toothHalfWidth, toothHalfHeight, center, rotation, toothRadius);
            B2Shape toothShape = createPolygonShape(body, def, tooth);
            setCustomColor(toothShape, 0x808080);
            rotation.PreMultiply(deltaRotation);
            release(tooth, center);
        }
        release(baseCenter, deltaRotation, rotation, def); return body;
    }

    private static void setCustomColor(B2Shape shape, int color) {
        B2SurfaceMaterial material = shape.GetSurfaceMaterial();
        material.SetCustomColor(color);
        shape.SetSurfaceMaterial(material);
        AbstractBox2DSample.release(material);
    }

    private B2RevoluteJointDef revoluteAt(B2Body a, B2Body b, float x, float y) {
        B2RevoluteJointDef def = new B2RevoluteJointDef(); B2Vec2 p = vector(x, y);
        B2Vec2 la = copyLocalPoint(a, p), lb = copyLocalPoint(b, p);
        def.SetBodyIdA(a.GetId()); def.SetBodyIdB(b.GetId()); def.SetLocalAnchorA(la); def.SetLocalAnchorB(lb);
        release(lb, la, p); return def;
    }

    @Override protected void beforeStep(float deltaSeconds) {
        if(left) motorSpeed = Math.max(-.3f, motorSpeed - .01f);
        if(right) motorSpeed = Math.min(.3f, motorSpeed + .01f);
        if(left || right) { driver.RevoluteSetMotorSpeed(motorSpeed); driver.WakeBodies(); }
    }
    @Override public void keyDown(int key) { if(key == 'A') left = true; if(key == 'D') right = true; }
    @Override public void keyUp(int key) { if(key == 'A') left = false; if(key == 'D') right = false; }

    @Override public List<Box2DSampleControl> controls() {
        return Arrays.asList(
                Box2DSampleControl.checkbox("Motor", () -> enableMotor ? 1 : 0,
                        value -> { enableMotor = value != 0; driver.RevoluteEnableMotor(enableMotor); driver.WakeBodies(); }),
                Box2DSampleControl.slider("Max Torque", 0, 100, 1, () -> motorTorque,
                        value -> { motorTorque = value; driver.RevoluteSetMaxMotorTorque(value); driver.WakeBodies(); }),
                Box2DSampleControl.slider("Speed", -.3f, .3f, .01f, () -> motorSpeed,
                        value -> { motorSpeed = value; driver.RevoluteSetMotorSpeed(value); driver.WakeBodies(); }));
    }
}
