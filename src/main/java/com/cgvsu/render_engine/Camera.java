package com.cgvsu.render_engine;

import static java.lang.Math.*;

import com.cgvsu.interfaces.CameraController;
import com.cgvsu.math.*;

public final class Camera implements CameraController {
    public static final double FOV = toRadians(40);
    public final String name;
    public Vec3 target = Vec3.ZERO;
    public double yaw = .45, pitch = .32, distance = 10;

    public Camera(String name) {
        this.name = name;
    }

    public Vec3 eye() {
        Vec3 back = new Vec3(sin(yaw) * cos(pitch), sin(pitch), cos(yaw) * cos(pitch));
        return target.add(back.mul(distance));
    }

    @Override
    public Mat4 view() {
        return Mat4.lookAt(eye(), target);
    }

    @Override
    public double near() {
        return distance * .001;
    }

    @Override
    public double far() {
        return distance * 1000;
    }

    @Override
    public Mat4 projection(double aspect) {
        return Mat4.perspective(FOV, aspect, near(), far());
    }

    // Упрощённое управление для проверки остальных модулей до объединения.
    @Override
    public void frame(Vec3 center, double radius, double aspect) {
        target = center;
        distance = Math.max(0.01, radius * 4);
    }

    @Override
    public void orbit(double dx, double dy) {
        yaw -= dx * 0.01;
        pitch = clamp(pitch + dy * 0.01, -1.5, 1.5);
    }

    @Override
    public void zoom(double steps) {
        distance = Math.max(0.01, distance - steps * 0.1);
    }

    @Override
    public void pan(double dx, double dy, double height) {
        target = target.add(new Vec3(-dx, dy, 0).mul(distance / Math.max(height, 1)));
    }

    @Override
    public String toString() {
        return name;
    }
}
