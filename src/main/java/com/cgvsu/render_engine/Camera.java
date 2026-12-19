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

    public Camera copy(String name) {
        Camera c = new Camera(name);
        c.target = target;
        c.yaw = yaw;
        c.pitch = pitch;
        c.distance = distance;
        return c;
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

    @Override
    public void frame(Vec3 center, double radius, double aspect) {
        target = center;
        distance = max(.00001, radius) * 1.21 / sin(atan(tan(FOV / 2) * min(1, max(.1, aspect))));
    }

    @Override
    public void orbit(double dx, double dy) {
        yaw -= dx * .009;
        pitch = clamp(pitch + dy * .009, -1.565, 1.565);
    }

    @Override
    public void zoom(double steps) {
        distance = clamp(distance * exp(-steps * .12), 1e-8, 1e14);
    }

    @Override
    public void pan(double dx, double dy, double height) {
        Vec3 back = eye().sub(target).unit(), right = Vec3.UP.cross(back).unit();
        double unit = 2 * distance * tan(FOV / 2) / max(1, height);
        target = target.add(right.mul(-dx * unit)).add(back.cross(right).mul(dy * unit));
    }

    @Override
    public String toString() {
        return name;
    }
}
