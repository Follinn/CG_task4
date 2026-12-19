package com.cgvsu.render_engine;

import java.util.ArrayList;
import java.util.List;

// Все камеры живут в сцене. Окно только показывает список и передаёт команды.
public final class CameraManager {
    private final List<Camera> cameras = new ArrayList<>();
    private int number = 1;
    private Camera active = new Camera("Камера 1");

    public CameraManager() {
        cameras.add(active);
    }

    public List<Camera> cameras() {
        return List.copyOf(cameras);
    }

    public Camera active() {
        return active;
    }

    public void select(Camera camera) {
        if (!cameras.contains(camera)) throw new IllegalArgumentException("Камеры нет в сцене");
        active = camera;
    }

    public void add() {
        Camera next = new Camera("Камера " + (++number));
        next.target = active.target;
        next.distance = active.distance;
        next.yaw = active.yaw;
        next.pitch = active.pitch;
        cameras.add(next);
        active = next;
    }

    public boolean removeActive() {
        if (cameras.size() == 1) return false;
        cameras.remove(active);
        active = cameras.getFirst();
        return true;
    }
}
