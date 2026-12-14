package com.cgvsu.math;

// Начальная версия поддерживает перенос. Вращение и масштаб добавляются в math.
public record Transform(Vec3 offset, Vec3 angles, Vec3 scale) {
    public static final Transform IDENTITY = new Transform(Vec3.ZERO, Vec3.ZERO, Vec3.ONE);

    public Mat4 matrix(Vec3 center) {
        return Mat4.translate(offset);
    }

    public Mat4 normals() {
        return Mat4.identity();
    }
}
