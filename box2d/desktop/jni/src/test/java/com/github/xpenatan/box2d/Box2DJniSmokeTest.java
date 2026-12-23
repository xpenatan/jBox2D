package com.github.xpenatan.box2d;

import com.github.xpenatan.jParser.api.NativeObject;
import com.github.xpenatan.jParser.loader.JParserLibraryLoaderListener;
import com.github.xpenatan.jparser.runtime.helper.NativeByteArray;
import com.github.xpenatan.box2d.sample.shared.Box2DSample;
import com.github.xpenatan.box2d.sample.shared.Box2DSampleEntry;
import com.github.xpenatan.box2d.sample.shared.Box2DSampleSettings;
import com.github.xpenatan.box2d.sample.shared.samples.Box2DSampleRegistry;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

/** End-to-end check that the generated JNI surface can drive Box2D 3.1.1. */
public class Box2DJniSmokeTest {

    @Test
    public void createStepAndDestroyWorld() throws Exception {
        loadBox2D();

        B2Vec2 gravity = new B2Vec2(0f, -10f);
        B2WorldDef worldDef = new B2WorldDef();
        B2BodyDef groundDef = new B2BodyDef();
        B2ChainDef chainDef = new B2ChainDef();
        B2Vec2 chainGhost1 = new B2Vec2(-3f, 0f);
        B2Vec2 chainStart = new B2Vec2(-2f, 0f);
        B2Vec2 chainEnd = new B2Vec2(2f, 0f);
        B2Vec2 chainGhost2 = new B2Vec2(3f, 0f);
        B2DistanceJointDef jointDef = new B2DistanceJointDef();
        B2BodyDef bodyDef = new B2BodyDef();
        B2Vec2 startPosition = new B2Vec2(0f, 5f);
        B2ShapeDef shapeDef = new B2ShapeDef();
        B2Polygon box = B2Polygon.CreateBox(0.5f, 0.5f);
        B2World world = null;
        B2Body ground = null;
        B2Chain chain = null;
        B2Body body = null;
        B2Body bodyAlias = null;
        B2Shape shape = null;
        B2Joint joint = null;
        B2DebugDrawEm debugDraw = null;

        try {
            assertEquals(3, B2.VersionMajor());
            assertEquals(1, B2.VersionMinor());
            assertEquals(1, B2.VersionRevision());

            worldDef.SetGravity(gravity);
            world = new B2World(worldDef);
            assertTrue(world.IsValid());

            ground = world.CreateBody(groundDef);
            assertEquals(1, chainDef.GetMaterialCount());
            chainDef.AddPoint(chainGhost1);
            chainDef.AddPoint(chainStart);
            chainDef.AddPoint(chainEnd);
            chainDef.AddPoint(chainGhost2);
            chain = ground.CreateChain(chainDef);
            assertTrue(chain.IsValid());
            assertEquals(1, chain.GetSegmentCount());

            bodyDef.SetType(B2.DynamicBody());
            bodyDef.SetPosition(startPosition);
            body = world.CreateBody(bodyDef);
            assertTrue(body.IsValid());
            bodyAlias = new B2Body(body.GetId());
            assertTrue("stored Box2D handle should round-trip", bodyAlias.IsValid());

            shapeDef.SetDensity(1f);
            shapeDef.SetEnableContactEvents(true);
            shape = body.CreatePolygonShape(shapeDef, box);
            assertTrue(shape.IsValid());
            assertEquals(1, body.GetShapeCount());

            final int[] drawCalls = {0};
            debugDraw = new B2DebugDrawEm() {
                @Override
                protected void DrawSolidPolygon(B2Transform transform, B2DebugPolygon polygon, float radius, int color) {
                    drawCalls[0]++;
                }
            };
            debugDraw.SetDrawShapes(true);
            debugDraw.DrawWorld(world);
            assertTrue("debug draw callback should reach Java", drawCalls[0] > 0);

            float beforeY = body.GetPosition().GetY();
            boolean sawContactBegin = false;
            for(int i = 0; i < 180; i++) {
                world.Step(1f / 60f, 4);
                B2ContactEvents contactEvents = world.GetContactEvents();
                try {
                    sawContactBegin |= contactEvents.GetBeginCount() > 0;
                }
                finally {
                    dispose(contactEvents);
                }
            }
            float afterY = body.GetPosition().GetY();
            assertTrue("dynamic body should move under gravity", afterY < beforeY);
            assertTrue("chain collision should emit a buffered contact event", sawContactBegin);

            jointDef.SetBodyIdA(ground.GetId());
            jointDef.SetBodyIdB(body.GetId());
            joint = world.CreateDistanceJoint(jointDef);
            assertTrue(joint.IsValid());
            assertEquals(B2.DistanceJoint(), joint.GetType());
        }
        finally {
            if(world != null && world.IsValid()) {
                world.Destroy();
            }
            dispose(debugDraw, joint, shape, bodyAlias, body, chain, ground, world, box, shapeDef, startPosition, bodyDef,
                    jointDef,
                    chainGhost2, chainEnd, chainStart, chainGhost1, chainDef, groundDef, worldDef, gravity);
        }
    }

    @Test
    public void pointerReturningFactoriesUseIndependentOwnedWrappers() throws Exception {
        loadBox2D();

        B2WorldDef worldDef = new B2WorldDef();
        B2BodyDef bodyDef = new B2BodyDef();
        B2World world = new B2World(worldDef);
        B2Body first = null;
        B2Body second = null;

        try {
            first = world.CreateBody(bodyDef);
            second = world.CreateBody(bodyDef);
            assertNotSame("CreateBody must not recycle one Java temporary", first, second);
            assertTrue("body IDs must remain independent", first.GetId() != second.GetId());
            assertTrue(first.native_hasOwnership());
            assertTrue(second.native_hasOwnership());
            assertTrue(first.IsValid());
            assertTrue(second.IsValid());
        }
        finally {
            if(world.IsValid()) world.Destroy();
            dispose(second, first, world, bodyDef, worldDef);
        }
    }

    @Test
    public void ported311MathCollisionAndRuntimeBindingsWork() throws Exception {
        loadBox2D();

        NativeByteArray bytes = new NativeByteArray(3);
        B2Timer timer = new B2Timer();
        B2Vec2 zero = new B2Vec2(0f, 0f);
        B2Vec2 xAxis = new B2Vec2(1f, 0f);
        B2Vec2 yAxis = new B2Vec2(0f, 1f);
        B2Vec2 translation = new B2Vec2(5f, 0f);
        B2Vec2 outside = new B2Vec2(4f, 4f);
        B2Vec2 capsulePoint1 = new B2Vec2(-1f, 0f);
        B2Vec2 capsulePoint2 = new B2Vec2(1f, 0f);
        B2Vec2 segmentPoint1 = new B2Vec2(-1f, 0f);
        B2Vec2 segmentPoint2 = new B2Vec2(1f, 0f);
        B2Vec2 otherSegmentPoint1 = new B2Vec2(0f, 2f);
        B2Vec2 otherSegmentPoint2 = new B2Vec2(0f, 3f);
        B2Vec2 hullPoint1 = new B2Vec2(-1f, -1f);
        B2Vec2 hullPoint2 = new B2Vec2(1f, -1f);
        B2Vec2 hullPoint3 = new B2Vec2(0f, 1f);
        B2Vec2 offset = new B2Vec2(2f, 3f);
        B2Vec2 targetCircleCenter = new B2Vec2(3f, 0f);
        B2Vec2 targetSegmentPoint1 = new B2Vec2(3f, -1f);
        B2Vec2 targetSegmentPoint2 = new B2Vec2(3f, 1f);
        B2Vec2 targetPolygonCenter = new B2Vec2(3f, 0f);
        B2Rot identity = new B2Rot(0f);
        B2Transform identityTransform = new B2Transform(zero, identity);
        B2Transform offsetTransform = new B2Transform(offset, identity);
        B2Plane plane = new B2Plane(yAxis, 2f);
        B2Circle circle = new B2Circle(zero, 0.5f);
        B2Circle targetCircle = new B2Circle(targetCircleCenter, 0.5f);
        B2Capsule capsule = new B2Capsule(capsulePoint1, capsulePoint2, 0.5f);
        B2Segment segment = new B2Segment(segmentPoint1, segmentPoint2);
        B2Segment targetSegment = new B2Segment(targetSegmentPoint1, targetSegmentPoint2);
        B2Polygon polygon = B2Polygon.CreateBox(1f, 1f);
        B2Polygon targetPolygon = B2Polygon.CreateOffsetBox(0.5f, 0.5f, targetPolygonCenter, identity);
        B2Hull hull = new B2Hull();
        B2ShapeProxy movingProxy = new B2ShapeProxy();
        B2ShapeCastInput shapeCastInput = new B2ShapeCastInput();

        try {
            bytes.copy(new byte[] {'a', 'b', 'c'});
            assertEquals(5381, B2.HashInit());
            assertEquals(193485963, B2.Hash(B2.HashInit(), bytes, 3));
            assertTrue(B2.GetByteCount() >= 0);

            long ticks = B2.GetTicks();
            B2.Yield();
            assertTrue(B2.GetMilliseconds(ticks) >= 0f);
            assertTrue(timer.GetTicks() != 0L);
            assertTrue(timer.GetMilliseconds() >= 0f);
            assertTrue(timer.GetMillisecondsAndReset() >= 0f);
            timer.Reset();

            assertTrue(B2.IsValidFloat(1f));
            assertFalse(B2.IsValidFloat(Float.NaN));
            assertEquals((float)Math.PI / 2f, B2.Atan2(1f, 0f), 0.0001f);

            B2CosSin cosSin = B2.ComputeCosSin((float)Math.PI / 2f);
            assertEquals(0f, cosSin.GetCosine(), 0.0001f);
            assertEquals(1f, cosSin.GetSine(), 0.0001f);

            B2Rot between = B2.ComputeRotationBetweenUnitVectors(xAxis, yAxis);
            assertTrue(between.IsValid());
            assertEquals((float)Math.PI / 2f, between.GetAngle(), 0.0001f);
            assertTrue(identity.IsValid());
            assertTrue(plane.IsValid());

            assertTrue(B2Collision.IsValidRay(zero, translation, 1f));
            assertTrue(B2Collision.ComputeCircleAABB(circle, identityTransform).IsValid());
            assertTrue(B2Collision.ComputeCapsuleAABB(capsule, identityTransform).IsValid());
            assertTrue(B2Collision.ComputePolygonAABB(polygon, identityTransform).IsValid());
            assertTrue(B2Collision.ComputeSegmentAABB(segment, identityTransform).IsValid());
            assertEquals((float)Math.PI * 0.25f, B2Collision.ComputeCircleMass(circle, 1f).GetMass(), 0.0001f);
            assertTrue(B2Collision.ComputeCapsuleMass(capsule, 1f).GetMass() > 0f);
            assertTrue(B2Collision.PointInCircle(zero, circle));
            assertTrue(B2Collision.PointInCapsule(zero, capsule));
            assertTrue(B2Collision.PointInPolygon(zero, polygon));
            assertFalse(B2Collision.PointInCircle(outside, circle));

            B2SegmentDistanceResult distance = B2Collision.SegmentDistance(
                    segmentPoint1, segmentPoint2, otherSegmentPoint1, otherSegmentPoint2);
            assertEquals(4f, distance.GetDistanceSquared(), 0.0001f);
            assertEquals(0f, distance.GetClosest1().GetY(), 0.0001f);
            assertEquals(2f, distance.GetClosest2().GetY(), 0.0001f);

            hull.AddPoint(hullPoint1);
            hull.AddPoint(hullPoint2);
            hull.AddPoint(hullPoint3);
            assertTrue(hull.Compute());
            assertEquals(3, B2Collision.MakeOffsetPolygon(hull, offset, identity).GetVertexCount());
            assertEquals(0.25f,
                    B2Collision.MakeOffsetRoundedPolygon(hull, offset, identity, 0.25f).GetRadius(), 0.0001f);

            movingProxy.SetCircle(circle);
            shapeCastInput.SetProxy(movingProxy);
            shapeCastInput.SetTranslation(translation);
            shapeCastInput.SetMaxFraction(1f);
            shapeCastInput.SetCanEncroach(false);
            assertTrue(B2Collision.ShapeCastCircle(shapeCastInput, targetCircle).GetHit());
            assertTrue(B2Collision.ShapeCastCapsule(shapeCastInput, capsule).GetIterations() >= 0);
            assertTrue(B2Collision.ShapeCastSegment(shapeCastInput, targetSegment).GetIterations() >= 0);
            assertTrue(B2Collision.ShapeCastPolygon(shapeCastInput, targetPolygon).GetIterations() >= 0);
            assertEquals(2f, B2Collision.MakeOffsetProxy(movingProxy, offset, identity).GetPoint(0).GetX(), 0.0001f);
            assertEquals(2f, B2Collision.TransformPolygon(offsetTransform, polygon).GetCentroid().GetX(), 0.0001f);
        }
        finally {
            dispose(shapeCastInput, movingProxy, hull, targetPolygon, polygon, targetSegment, segment, capsule,
                    targetCircle, circle, plane, offsetTransform, identityTransform, identity, targetPolygonCenter,
                    targetSegmentPoint2, targetSegmentPoint1, targetCircleCenter, offset, hullPoint3, hullPoint2,
                    hullPoint1, otherSegmentPoint2, otherSegmentPoint1, segmentPoint2, segmentPoint1, capsulePoint2,
                    capsulePoint1, outside, translation, yAxis, xAxis, zero, timer, bytes);
        }
    }

    @Test
    public void ported311WorldAndJointBindingsRoundTrip() throws Exception {
        loadBox2D();

        B2WorldDef worldDef = new B2WorldDef();
        B2BodyDef groundDef = new B2BodyDef();
        B2BodyDef bodyDef = new B2BodyDef();
        B2ShapeDef shapeDef = new B2ShapeDef();
        B2ChainDef chainDef = new B2ChainDef();
        B2DistanceJointDef distanceDef = new B2DistanceJointDef();
        B2MotorJointDef motorDef = new B2MotorJointDef();
        B2MouseJointDef mouseDef = new B2MouseJointDef();
        B2PrismaticJointDef prismaticDef = new B2PrismaticJointDef();
        B2RevoluteJointDef revoluteDef = new B2RevoluteJointDef();
        B2WeldJointDef weldDef = new B2WeldJointDef();
        B2WheelJointDef wheelDef = new B2WheelJointDef();
        B2Vec2 bodyPosition = new B2Vec2(2f, 0f);
        B2Vec2 zero = new B2Vec2(0f, 0f);
        B2Vec2 xAxis = new B2Vec2(1f, 0f);
        B2Vec2 yAxis = new B2Vec2(0f, 1f);
        B2Vec2 velocity = new B2Vec2(2f, 3f);
        B2Vec2 motorOffset = new B2Vec2(0.25f, -0.5f);
        B2Vec2 mouseTarget = new B2Vec2(3f, 4f);
        B2Vec2 chainGhost1 = new B2Vec2(-3f, 0f);
        B2Vec2 chainStart = new B2Vec2(-2f, 0f);
        B2Vec2 chainEnd = new B2Vec2(2f, 0f);
        B2Vec2 chainGhost2 = new B2Vec2(3f, 0f);
        B2Circle circle = new B2Circle(zero, 0.5f);
        B2World world = null;
        B2Body ground = null;
        B2Body body = null;
        B2Shape shape = null;
        B2Chain chain = null;
        B2Shape chainSegment = null;
        B2Joint distance = null;
        B2Joint motor = null;
        B2Joint mouse = null;
        B2Joint prismatic = null;
        B2Joint revolute = null;
        B2Joint weld = null;
        B2Joint wheel = null;

        try {
            bodyDef.SetType(B2.DynamicBody());
            bodyDef.SetPosition(bodyPosition);
            world = new B2World(worldDef);
            ground = world.CreateBody(groundDef);
            body = world.CreateBody(bodyDef);

            body.SetName("ported-3.1.1-body");
            assertEquals("ported-3.1.1-body", body.GetName().data());
            assertEquals(world.GetId(), body.GetWorldId());
            body.SetLinearVelocity(velocity);
            assertEquals(2f, body.GetLocalPointVelocity(zero).GetX(), 0.0001f);
            assertEquals(3f, body.GetWorldPointVelocity(bodyPosition).GetY(), 0.0001f);
            body.EnableContactEvents(true);
            body.EnableHitEvents(true);

            shape = body.CreateCircleShape(shapeDef, circle);
            shape.SetMaterial(17);
            assertEquals(17, shape.GetMaterial());
            assertEquals(world.GetId(), shape.GetWorldId());

            chainDef.AddPoint(chainGhost1);
            chainDef.AddPoint(chainStart);
            chainDef.AddPoint(chainEnd);
            chainDef.AddPoint(chainGhost2);
            chain = ground.CreateChain(chainDef);
            chain.SetMaterial(23);
            assertEquals(23, chain.GetMaterial());
            assertEquals(world.GetId(), chain.GetWorldId());
            chainSegment = chain.GetSegment(0);
            assertEquals(chain.GetId(), chainSegment.GetParentChainId());
            assertTrue(chainSegment.GetChainSegment().GetSegment().GetPoint1().IsValid());

            long groundId = ground.GetId();
            long bodyId = body.GetId();

            distanceDef.SetBodyIdA(groundId);
            distanceDef.SetBodyIdB(bodyId);
            distance = world.CreateDistanceJoint(distanceDef);
            assertEquals(world.GetId(), distance.GetWorldId());
            distance.DistanceSetLength(2.25f);
            distance.DistanceEnableSpring(true);
            distance.DistanceSetSpringHertz(5.5f);
            distance.DistanceSetSpringDampingRatio(0.25f);
            distance.DistanceEnableLimit(true);
            distance.DistanceSetLengthRange(1.25f, 3.5f);
            distance.DistanceEnableMotor(true);
            distance.DistanceSetMotorSpeed(1.75f);
            distance.DistanceSetMaxMotorForce(12f);
            assertEquals(2.25f, distance.DistanceGetLength(), 0.0001f);
            assertTrue(distance.DistanceGetCurrentLength() >= 0f);
            assertTrue(distance.DistanceIsSpringEnabled());
            assertEquals(5.5f, distance.DistanceGetSpringHertz(), 0.0001f);
            assertEquals(0.25f, distance.DistanceGetSpringDampingRatio(), 0.0001f);
            assertTrue(distance.DistanceIsLimitEnabled());
            assertEquals(1.25f, distance.DistanceGetMinLength(), 0.0001f);
            assertEquals(3.5f, distance.DistanceGetMaxLength(), 0.0001f);
            assertTrue(distance.DistanceIsMotorEnabled());
            assertEquals(1.75f, distance.DistanceGetMotorSpeed(), 0.0001f);
            assertEquals(12f, distance.DistanceGetMaxMotorForce(), 0.0001f);
            assertTrue(distance.DistanceGetMotorForce() >= 0f);
            distance.SetConstraintTuning(7f, 0.4f);
            assertEquals(7f, distance.GetConstraintTuning().GetHertz(), 0.0001f);
            assertEquals(0.4f, distance.GetConstraintTuning().GetDampingRatio(), 0.0001f);

            motorDef.SetBodyIdA(groundId);
            motorDef.SetBodyIdB(bodyId);
            motor = world.CreateMotorJoint(motorDef);
            motor.MotorSetLinearOffset(motorOffset);
            motor.MotorSetAngularOffset(0.2f);
            motor.MotorSetMaxForce(15f);
            motor.MotorSetMaxTorque(8f);
            motor.MotorSetCorrectionFactor(0.35f);
            assertEquals(0.25f, motor.MotorGetLinearOffset().GetX(), 0.0001f);
            assertEquals(0.2f, motor.MotorGetAngularOffset(), 0.0001f);
            assertEquals(15f, motor.MotorGetMaxForce(), 0.0001f);
            assertEquals(8f, motor.MotorGetMaxTorque(), 0.0001f);
            assertEquals(0.35f, motor.MotorGetCorrectionFactor(), 0.0001f);

            mouseDef.SetBodyIdA(groundId);
            mouseDef.SetBodyIdB(bodyId);
            mouse = world.CreateMouseJoint(mouseDef);
            mouse.MouseSetTarget(mouseTarget);
            mouse.MouseSetSpringHertz(9f);
            mouse.MouseSetSpringDampingRatio(0.6f);
            mouse.MouseSetMaxForce(100f);
            assertEquals(3f, mouse.MouseGetTarget().GetX(), 0.0001f);
            assertEquals(9f, mouse.MouseGetSpringHertz(), 0.0001f);
            assertEquals(0.6f, mouse.MouseGetSpringDampingRatio(), 0.0001f);
            assertEquals(100f, mouse.MouseGetMaxForce(), 0.0001f);

            prismaticDef.SetBodyIdA(groundId);
            prismaticDef.SetBodyIdB(bodyId);
            prismaticDef.SetLocalAxisA(xAxis);
            prismatic = world.CreatePrismaticJoint(prismaticDef);
            prismatic.SetLocalAxisA(yAxis);
            prismatic.PrismaticEnableSpring(true);
            prismatic.PrismaticSetSpringHertz(4f);
            prismatic.PrismaticSetSpringDampingRatio(0.3f);
            prismatic.PrismaticSetTargetTranslation(0.5f);
            prismatic.PrismaticEnableLimit(true);
            prismatic.PrismaticSetLimits(-1f, 2f);
            prismatic.PrismaticEnableMotor(true);
            prismatic.PrismaticSetMotorSpeed(2.5f);
            prismatic.PrismaticSetMaxMotorForce(20f);
            assertEquals(1f, prismatic.GetLocalAxisA().GetY(), 0.0001f);
            assertTrue(prismatic.PrismaticIsSpringEnabled());
            assertEquals(4f, prismatic.PrismaticGetSpringHertz(), 0.0001f);
            assertEquals(0.3f, prismatic.PrismaticGetSpringDampingRatio(), 0.0001f);
            assertEquals(0.5f, prismatic.PrismaticGetTargetTranslation(), 0.0001f);
            assertTrue(prismatic.PrismaticIsLimitEnabled());
            assertEquals(-1f, prismatic.PrismaticGetLowerLimit(), 0.0001f);
            assertEquals(2f, prismatic.PrismaticGetUpperLimit(), 0.0001f);
            assertTrue(prismatic.PrismaticIsMotorEnabled());
            assertEquals(2.5f, prismatic.PrismaticGetMotorSpeed(), 0.0001f);
            assertEquals(20f, prismatic.PrismaticGetMaxMotorForce(), 0.0001f);

            revoluteDef.SetBodyIdA(groundId);
            revoluteDef.SetBodyIdB(bodyId);
            revolute = world.CreateRevoluteJoint(revoluteDef);
            revolute.RevoluteEnableSpring(true);
            revolute.RevoluteSetSpringHertz(3f);
            revolute.RevoluteSetSpringDampingRatio(0.2f);
            revolute.RevoluteSetTargetAngle(0.4f);
            revolute.RevoluteEnableLimit(true);
            revolute.RevoluteSetLimits(-0.5f, 0.75f);
            revolute.RevoluteEnableMotor(true);
            revolute.RevoluteSetMotorSpeed(1.5f);
            revolute.RevoluteSetMaxMotorTorque(11f);
            assertTrue(revolute.RevoluteIsSpringEnabled());
            assertEquals(3f, revolute.RevoluteGetSpringHertz(), 0.0001f);
            assertEquals(0.2f, revolute.RevoluteGetSpringDampingRatio(), 0.0001f);
            assertEquals(0.4f, revolute.RevoluteGetTargetAngle(), 0.0001f);
            assertTrue(revolute.RevoluteIsLimitEnabled());
            assertEquals(-0.5f, revolute.RevoluteGetLowerLimit(), 0.0001f);
            assertEquals(0.75f, revolute.RevoluteGetUpperLimit(), 0.0001f);
            assertTrue(revolute.RevoluteIsMotorEnabled());
            assertEquals(1.5f, revolute.RevoluteGetMotorSpeed(), 0.0001f);
            assertEquals(11f, revolute.RevoluteGetMaxMotorTorque(), 0.0001f);

            weldDef.SetBodyIdA(groundId);
            weldDef.SetBodyIdB(bodyId);
            weld = world.CreateWeldJoint(weldDef);
            weld.WeldSetLinearHertz(2f);
            weld.WeldSetLinearDampingRatio(0.45f);
            weld.WeldSetAngularHertz(6f);
            weld.WeldSetAngularDampingRatio(0.55f);
            assertEquals(2f, weld.WeldGetLinearHertz(), 0.0001f);
            assertEquals(0.45f, weld.WeldGetLinearDampingRatio(), 0.0001f);
            assertEquals(6f, weld.WeldGetAngularHertz(), 0.0001f);
            assertEquals(0.55f, weld.WeldGetAngularDampingRatio(), 0.0001f);

            wheelDef.SetBodyIdA(groundId);
            wheelDef.SetBodyIdB(bodyId);
            wheelDef.SetLocalAxisA(yAxis);
            wheel = world.CreateWheelJoint(wheelDef);
            wheel.WheelEnableSpring(true);
            wheel.WheelSetSpringHertz(7f);
            wheel.WheelSetSpringDampingRatio(0.65f);
            wheel.WheelEnableLimit(true);
            wheel.WheelSetLimits(-0.75f, 1.25f);
            wheel.WheelEnableMotor(true);
            wheel.WheelSetMotorSpeed(3.25f);
            wheel.WheelSetMaxMotorTorque(13f);
            assertTrue(wheel.WheelIsSpringEnabled());
            assertEquals(7f, wheel.WheelGetSpringHertz(), 0.0001f);
            assertEquals(0.65f, wheel.WheelGetSpringDampingRatio(), 0.0001f);
            assertTrue(wheel.WheelIsLimitEnabled());
            assertEquals(-0.75f, wheel.WheelGetLowerLimit(), 0.0001f);
            assertEquals(1.25f, wheel.WheelGetUpperLimit(), 0.0001f);
            assertTrue(wheel.WheelIsMotorEnabled());
            assertEquals(3.25f, wheel.WheelGetMotorSpeed(), 0.0001f);
            assertEquals(13f, wheel.WheelGetMaxMotorTorque(), 0.0001f);

            world.Step(1f / 60f, 1);
            assertTrue(world.GetProfile().GetStep() >= 0f);
            assertEquals(2, world.GetCounters().GetBodyCount());
            assertTrue(world.GetCounters().GetShapeCount() >= 2);
            assertTrue(world.GetCounters().GetJointCount() >= 7);
            assertEquals(12, world.GetCounters().GetColorCountLength());
        }
        finally {
            if(world != null && world.IsValid()) {
                world.Destroy();
            }
            dispose(wheel, weld, revolute, prismatic, mouse, motor, distance, chainSegment, chain, shape, body,
                    ground, world, circle, chainGhost2, chainEnd, chainStart, chainGhost1, mouseTarget,
                    motorOffset, velocity, yAxis, xAxis, zero, bodyPosition, wheelDef, weldDef, revoluteDef,
                    prismaticDef, mouseDef, motorDef, distanceDef, chainDef, shapeDef, bodyDef, groundDef, worldDef);
        }
    }

    @Test
    public void reuseMoverResultAcrossContactsAndFreeMotion() throws Exception {
        loadBox2D();
        B2World world = new B2World();
        B2BodyDef bodyDef = new B2BodyDef();
        B2ShapeDef shapeDef = new B2ShapeDef();
        B2Body ground = world.CreateBody(bodyDef);
        B2Shape floor = ground.CreatePolygonShape(shapeDef, B2Polygon.CreateBox(6f, 0.5f));
        B2Vec2 bottom = new B2Vec2(0f, 0.99f);
        B2Vec2 top = new B2Vec2(0f, 1.59f);
        B2Capsule mover = new B2Capsule(bottom, top, 0.5f);
        B2Vec2 delta = new B2Vec2(0.2f, -0.2f);
        B2Vec2 velocity = new B2Vec2(2f, -2f);
        B2QueryFilter filter = new B2QueryFilter();
        B2MoverResult result = new B2MoverResult();
        B2MoverResult original = null;
        try {
            original = world.SolveMover(mover, delta, velocity, filter, filter, 1);
            world.SolveMoverInto(mover, delta, velocity, filter, filter, 1, result);
            assertEquals(1, result.GetPlaneCount());
            assertEquals(original.GetPlanePush(0), result.GetPlanePush(0), 0f);
            assertEquals(0f, result.GetClippedVelocity().GetY(), 0f);

            world.SolveMoverWithSurfaceOverridesInto(mover, delta, velocity, filter, filter,
                    floor.GetId(), 0.025f, false, 0L, 0f, true, 1, result);
            assertEquals(0.025f, result.GetPlanePush(0), 0f);
            assertEquals(velocity.GetY(), result.GetClippedVelocity().GetY(), 0f);
            assertTrue(result.GetIterationCount() > 0);

            filter.SetMaskBits(0L);
            world.SolveMoverInto(mover, delta, velocity, filter, filter, 5, result);
            assertEquals(0, result.GetPlaneCount());
            assertEquals(0, result.GetIterationCount());
            assertEquals(delta.GetY(), result.GetTranslation().GetY(), 0.0001f);
            assertEquals(velocity.GetY(), result.GetClippedVelocity().GetY(), 0f);
            assertEquals(1, original.GetPlaneCount());
            assertEquals(0f, original.GetClippedVelocity().GetY(), 0f);
        }
        finally {
            world.Destroy();
            dispose(original, result, filter, velocity, delta, mover, top, bottom, floor, ground, shapeDef, bodyDef, world);
        }
    }

    @Test
    public void everyOfficialSampleConstructsStepsAndDisposes() throws Exception {
        loadBox2D();

        Box2DSampleSettings settings = new Box2DSampleSettings();
        int count = 0;
        for(Box2DSampleEntry entry : Box2DSampleRegistry.entries()) {
            Box2DSample sample = null;
            try {
                sample = entry.create();
                assertTrue(entry.displayName() + " created an invalid world", sample.world().IsValid());
                sample.step(1.0f / 60.0f, settings);
                sample.controls();
                count++;
            }
            catch(Throwable throwable) {
                throw new AssertionError("Failed sample: " + entry.displayName(), throwable);
            }
            finally {
                if(sample != null) sample.dispose();
            }
        }

        assertEquals("the catalog must match Box2D 3.1.1's registrations", 110, count);
    }

    private static void loadBox2D() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<Throwable>();

        JBox2DLoader.init(new JParserLibraryLoaderListener() {
            @Override
            public void onLoad(boolean success, Throwable throwable) {
                if(!success) {
                    error.set(throwable != null ? throwable : new RuntimeException("jBox2D JNI loader returned false"));
                }
                latch.countDown();
            }
        });

        assertTrue("jBox2D JNI loader did not finish", latch.await(10, TimeUnit.SECONDS));
        if(error.get() != null) {
            throw new AssertionError("jBox2D JNI loader failed", error.get());
        }
    }

    private static void dispose(NativeObject... objects) {
        for(NativeObject object : objects) {
            if(object != null && object.native_hasOwnership() && !object.isDisposed()) {
                object.dispose();
            }
        }
    }
}
