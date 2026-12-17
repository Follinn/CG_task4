package com.cgvsu;

import static org.junit.jupiter.api.Assertions.*;

import com.cgvsu.math.*;
import com.cgvsu.model.*;
import com.cgvsu.model.Model.*;
import com.cgvsu.render_engine.*;

import org.junit.jupiter.api.Test;

import java.util.*;

class RenderTest {
    final Camera camera = new Camera("A");
    final com.cgvsu.interfaces.Renderer engine = new RenderEngine();
    RenderOptions options = new RenderOptions(false, true, true);
    Frame frame;

    private static Model polygon(boolean concave) {
        List<Vec3> v =
                new ArrayList<>(List.of(Vec3.ZERO, new Vec3(1, 0, 0), new Vec3(1, 1, 0), Vec3.UP));
        if (concave) v.add(3, new Vec3(.5, .25, 0));
        List<Corner> corners = new ArrayList<>();
        for (int i = 0; i < v.size(); i++) corners.add(new Corner(i, 0));
        return new Model(v, List.of(new UV(0, 1)), List.of(corners));
    }

    final Item square = new Item("quad", polygon(false));

    RenderTest() {
        camera.pitch = 0;
        camera.yaw = 0;
        camera.target = square.pivot;
        camera.distance = 2;
    }

    @Test
    void neutralStudioMaterial() {
        frame = engine.render(List.of(square), camera, 100, 100, options);
        int pixel = frame.pixels[5050];
        int red = (pixel >> 16) & 255;
        int green = (pixel >> 8) & 255;
        int blue = pixel & 255;
        assertTrue(red > 0 && red < 255);
        assertEquals(red, green);
        assertEquals(green, blue);
    }

    @Test
    void textureSeamKeepsBothColors() {
        // Два треугольника используют общие вершины, но разные участки текстуры.
        var lower = List.of(new Corner(0, 0), new Corner(1, 0), new Corner(2, 0));
        var upper = List.of(new Corner(0, 1), new Corner(2, 1), new Corner(3, 1));
        var model =
                new Model(
                        square.model().vertices(),
                        List.of(new UV(.25, .5), new UV(.75, .5)),
                        List.of(lower, upper));
        var item = new Item("seam", model);
        item.texture = new Item.Texture(2, 1, new int[] {0xff0000, 0x00ff00}, "colors");
        options = new RenderOptions(false, true, false);
        frame = engine.render(List.of(item), camera, 100, 100, options);
        assertEquals(0xffff0000, frame.pixels[6060]);
        assertEquals(0xff00ff00, frame.pixels[4040]);
    }

    @Test
    void cameraMovementRecomputesProjection() {
        frame = engine.render(List.of(square), camera, 100, 100, options);
        int[] first = frame.pixels.clone();
        camera.orbit(60, 0);
        frame = engine.render(List.of(square), camera, 100, 100, options);
        assertFalse(Arrays.equals(first, frame.pixels));
        camera.orbit(-60, 0);
        frame = engine.render(List.of(square), camera, 100, 100, options);
        assertArrayEquals(first, frame.pixels);
    }

    @Test
    void zBufferBothOrders() {
        Item closer = new Item("front", square.model());
        closer.transform = new Transform(new Vec3(0, 0, .1), Vec3.ZERO, Vec3.ONE);
        frame = engine.render(List.of(square, closer), camera, 100, 100, options);
        assertEquals(1, frame.objects[5050]);
        frame = engine.render(List.of(closer, square), camera, 100, 100, options);
        assertEquals(0, frame.objects[5050]);
    }

    @Test
    void textureAndModes() {
        options = new RenderOptions(false, true, false);
        square.texture = new Item.Texture(2, 2, new int[] {1, 2, 3, 4}, "test");
        frame = engine.render(List.of(square), camera, 100, 100, options);
        assertEquals(0xff000001, frame.pixels[5050]);
        options = new RenderOptions(false, false, false);
        frame = engine.render(List.of(square), camera, 100, 100, options);
        assertEquals(0xff000000 | square.color, frame.pixels[5050]);
        options = new RenderOptions(true, false, false);
        frame = engine.render(List.of(square), camera, 100, 100, options);
        assertTrue(Arrays.stream(frame.pixels).anyMatch(p -> p == 0xff10212e));
    }

    @Test
    void behindCamera() {
        square.transform = new Transform(new Vec3(0, 0, 3), Vec3.ZERO, Vec3.ONE);
        frame = engine.render(List.of(square), camera, 100, 100, options);
        assertEquals(-1, frame.objects[5050]);
    }

    @Test
    void nearPlaneIntersection() {
        camera.distance = .25;
        square.transform = new Transform(Vec3.ZERO, new Vec3(0, 60, 0), Vec3.ONE);
        frame = engine.render(List.of(square), camera, 100, 100, options);
        assertEquals(0, frame.objects[5050]);
        assertTrue(Arrays.stream(frame.pixels).anyMatch(p -> p != 0));
    }

    @Test
    void hiddenObjectIsNotPickable() {
        frame = engine.render(List.of(square), camera, 40, 40, options);
        square.visible = false;
        frame = engine.render(List.of(square), camera, 40, 40, options);
        assertTrue(Arrays.stream(frame.objects).allMatch(p -> p == -1));
    }
}
