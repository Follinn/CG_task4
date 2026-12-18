package com.cgvsu;

import static org.junit.jupiter.api.Assertions.*;

import com.cgvsu.render_engine.*;

import org.junit.jupiter.api.Test;

class CameraManagerTest {
    @Test
    void switchingKeepsEachView() {
        CameraManager scene = new CameraManager();
        Camera first = scene.active();
        first.orbit(15, 20);
        scene.add();
        Camera second = scene.active();
        assertNotSame(first, second);
        assertEquals(first.eye(), second.eye());
        second.zoom(1);
        scene.select(first);
        assertNotEquals(scene.active().eye(), second.eye());
    }

    @Test
    void cannotRemoveLastCamera() {
        CameraManager scene = new CameraManager();
        assertFalse(scene.removeActive());
        scene.add();
        Camera removed = scene.active();
        assertTrue(scene.removeActive());
        assertEquals(1, scene.cameras().size());
        assertThrows(IllegalArgumentException.class, () -> scene.select(removed));
    }
}
