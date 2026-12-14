package com.cgvsu.math;

public record Vec3(double x, double y, double z) {
    public static final Vec3 ZERO = new Vec3(0, 0, 0),
            ONE = new Vec3(1, 1, 1),
            UP = new Vec3(0, 1, 0);

    public Vec3 add(Vec3 b) {
        return new Vec3(x + b.x, y + b.y, z + b.z);
    }

    public Vec3 sub(Vec3 b) {
        return new Vec3(x - b.x, y - b.y, z - b.z);
    }

    public Vec3 mul(double s) {
        return new Vec3(x * s, y * s, z * s);
    }

    public double dot(Vec3 b) {
        return x * b.x + y * b.y + z * b.z;
    }

    public Vec3 cross(Vec3 b) {
        return new Vec3(y * b.z - z * b.y, z * b.x - x * b.z, x * b.y - y * b.x);
    }

    public double length() {
        return Math.sqrt(dot(this));
    }

    public Vec3 unit() {
        double n = length();
        return n == 0 ? ZERO : mul(1 / n);
    }

    public double axis(int i) {
        return i == 0 ? x : i == 1 ? y : z;
    }
}
