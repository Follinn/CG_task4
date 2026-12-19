package com.cgvsu;

import static org.junit.jupiter.api.Assertions.*;

import com.cgvsu.math.*;

import org.junit.jupiter.api.Test;

class MatrixTest {
    @Test
    void rotateAroundZ() {
        Mat4 rotation = Mat4.rotation(new Vec3(0, 0, 90));
        Vec3 x = new Vec3(1, 0, 0);
        assertEquals(0, rotation.point(x).sub(Vec3.UP).length(), 1e-8);
    }

    @Test
    void scaleThenMove() {
        Mat4 matrix = Mat4.translate(Vec3.ONE).mul(Mat4.scale(new Vec3(2, 3, 4)));
        assertEquals(new Vec3(3, 4, 5), matrix.point(Vec3.ONE));
        assertEquals(new Vec3(2, 3, 4), matrix.direction(Vec3.ONE));
    }
}
