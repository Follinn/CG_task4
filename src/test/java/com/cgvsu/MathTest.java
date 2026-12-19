package com.cgvsu;

import static org.junit.jupiter.api.Assertions.*;

import com.cgvsu.math.*;
import com.cgvsu.render_engine.Camera;

import org.junit.jupiter.api.Test;

class MathTest {
    @Test
    void orderAndPivot() {
        Vec3 pivot = new Vec3(3, 0, 0);
        Transform t = new Transform(new Vec3(1, 2, 3), new Vec3(0, 0, 90), new Vec3(2, 1, 1));
        assertEquals(
                0, t.matrix(pivot).point(new Vec3(4, 0, 0)).sub(new Vec3(4, 4, 3)).length(), 1e-8);
    }

    @Test
    void normalsStayPerpendicular() {
        Transform t = new Transform(Vec3.ONE, new Vec3(32, 60, 21), new Vec3(2, 3, 7));
        Vec3 d = t.matrix(Vec3.ZERO).direction(new Vec3(1, 1, 0));
        assertEquals(0, d.dot(t.normals().direction(new Vec3(-1, 1, 0))), 1e-10);
    }

    @Test
    void invalidScale() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Transform(Vec3.ZERO, Vec3.ZERO, Vec3.ZERO));
    }

    @Test
    void projectionPlanes() {
        Camera c = new Camera("A");
        Mat4 p = c.projection(1);
        assertEquals(-1, p.point(new Vec3(0, 0, -c.near())).z(), 1e-8);
        assertEquals(1, p.point(new Vec3(0, 0, -c.far())).z(), 1e-8);
    }

    @Test
    void camerasAreIndependent() {
        Camera c = new Camera("A"), b = c.copy("B");
        b.orbit(15, 1000);
        b.pan(10, 30, 500);
        b.zoom(-2);
        assertEquals(0, b.view().point(b.target).sub(new Vec3(0, 0, -b.distance)).length(), 1e-8);
        assertEquals(Vec3.ZERO, c.target);
        assertEquals(10, c.distance);
    }

    @Test
    void frameFitsPortraitWindow() {
        Camera camera = new Camera("A");
        camera.frame(Vec3.ONE, 2, .5);
        Vec3 center = camera.view().point(Vec3.ONE);
        Vec3 right = camera.projection(.5).point(center.add(new Vec3(2, 0, 0)));
        assertTrue(right.x() > 0 && right.x() < 1);
    }
}
