package com.cgvsu.math;

public record Transform(Vec3 offset, Vec3 angles, Vec3 scale) {
    public static final Transform IDENTITY = new Transform(Vec3.ZERO, Vec3.ZERO, Vec3.ONE);

    public Transform {
        for (int i = 0; i < 3; i++)
            if (!Double.isFinite(offset.axis(i))
                    || !Double.isFinite(angles.axis(i))
                    || !Double.isFinite(scale.axis(i))
                    || scale.axis(i) <= 0)
                throw new IllegalArgumentException(
                        "Проверьте числа. Масштаб должен быть больше нуля.");
    }

    public Mat4 matrix(Vec3 center) {
        // Справа налево: сдвигаем центр в начало координат, меняем размер,
        // поворачиваем, возвращаем центр на место и добавляем перенос.
        return Mat4.translate(offset.add(center))
                .mul(Mat4.rotation(angles))
                .mul(Mat4.scale(scale))
                .mul(Mat4.translate(center.mul(-1)));
    }

    // Для нормалей нужна обратная транспонированная линейная часть.
    public Mat4 normals() {
        return Mat4.rotation(angles)
                .mul(Mat4.scale(new Vec3(1 / scale.x(), 1 / scale.y(), 1 / scale.z())));
    }
}
