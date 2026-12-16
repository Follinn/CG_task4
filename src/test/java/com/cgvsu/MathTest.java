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
}
