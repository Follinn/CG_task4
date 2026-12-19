package com.cgvsu.math;

import static java.lang.Math.*;

// Матрица 4 на 4. Первый индекс — строка, второй — столбец.
public class Mat4 {
    private final double[][] data = new double[4][4];

    public static Mat4 identity() {
        Mat4 result = new Mat4();
        for (int i = 0; i < 4; i++) result.data[i][i] = 1;
        return result;
    }

    public Mat4 mul(Mat4 other) {
        Mat4 result = new Mat4();
        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 4; j++) {
                for (int k = 0; k < 4; k++) {
                    result.data[i][j] += data[i][k] * other.data[k][j];
                }
            }
        }
        return result;
    }

    // Умножение строки матрицы на столбец (x, y, z, w).
    private double row(int i, Vec3 v, double w) {
        return data[i][0] * v.x() + data[i][1] * v.y() + data[i][2] * v.z() + data[i][3] * w;
    }

    public Vec3 point(Vec3 v) {
        // Для точки w = 1. После перспективной проекции делим на новое w.
        double w = row(3, v, 1);
        return new Vec3(row(0, v, 1) / w, row(1, v, 1) / w, row(2, v, 1) / w);
    }

    public Vec3 direction(Vec3 v) {
        // Перенос не меняет направление, поэтому w = 0.
        return new Vec3(row(0, v, 0), row(1, v, 0), row(2, v, 0));
    }

    public static Mat4 translate(Vec3 t) {
        Mat4 result = identity();
        result.data[0][3] = t.x();
        result.data[1][3] = t.y();
        result.data[2][3] = t.z();
        return result;
    }

    public static Mat4 scale(Vec3 s) {
        Mat4 result = identity();
        result.data[0][0] = s.x();
        result.data[1][1] = s.y();
        result.data[2][2] = s.z();
        return result;
    }

    public static Mat4 rotation(Vec3 degrees) {
        double x = toRadians(degrees.x());
        double y = toRadians(degrees.y());
        double z = toRadians(degrees.z());

        Mat4 rx = identity();
        rx.data[1][1] = cos(x);
        rx.data[1][2] = -sin(x);
        rx.data[2][1] = sin(x);
        rx.data[2][2] = cos(x);

        Mat4 ry = identity();
        ry.data[0][0] = cos(y);
        ry.data[0][2] = sin(y);
        ry.data[2][0] = -sin(y);
        ry.data[2][2] = cos(y);

        Mat4 rz = identity();
        rz.data[0][0] = cos(z);
        rz.data[0][1] = -sin(z);
        rz.data[1][0] = sin(z);
        rz.data[1][1] = cos(z);

        // Самая правая матрица действует первой.
        return rz.mul(ry).mul(rx);
    }

    public static Mat4 lookAt(Vec3 eye, Vec3 target) {
        Vec3 back = eye.sub(target).unit();
        Vec3 right = Vec3.UP.cross(back).unit();
        Vec3 up = back.cross(right);
        Mat4 result = identity();
        result.data[0] = new double[] {right.x(), right.y(), right.z(), -right.dot(eye)};
        result.data[1] = new double[] {up.x(), up.y(), up.z(), -up.dot(eye)};
        result.data[2] = new double[] {back.x(), back.y(), back.z(), -back.dot(eye)};
        return result;
    }

    public static Mat4 perspective(double fov, double aspect, double near, double far) {
        double f = 1 / tan(fov / 2);
        Mat4 result = new Mat4();
        result.data[0][0] = f / aspect;
        result.data[1][1] = f;
        result.data[2][2] = (far + near) / (near - far);
        result.data[2][3] = 2 * far * near / (near - far);
        result.data[3][2] = -1;
        return result;
    }
}
