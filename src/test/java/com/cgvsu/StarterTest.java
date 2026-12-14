package com.cgvsu;

import static org.junit.jupiter.api.Assertions.*;

import com.cgvsu.interfaces.*;
import com.cgvsu.math.Mat4;
import com.cgvsu.model.*;
import com.cgvsu.objreader.ObjIO;
import com.cgvsu.render_engine.*;

import org.junit.jupiter.api.Test;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

class StarterTest {
    private final ModelIO files = new ObjIO();
    private final CameraController camera = new Camera("Камера");
    private final Renderer renderer = new RenderEngine();
    private final RenderOptions options = new RenderOptions(true, false, false);

    private Model cube() throws IOException {
        InputStream input = getClass().getResourceAsStream("cube.obj");
        assertNotNull(input);
        try (var reader =
                new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            return files.read(reader);
        }
    }

    @Test
    void cubeRoundTrip() throws IOException {
        Model model = cube();
        assertEquals(8, model.vertices().size());
        assertEquals(6, model.faces().size());
        assertEquals(4, model.uv().size());
        assertEquals(0, model.faces().getFirst().getFirst().vertex());
        StringWriter text = new StringWriter();
        files.write(text, model, Mat4.identity());
        assertEquals(model, files.read(new BufferedReader(new StringReader(text.toString()))));
    }

    @Test
    void movingCameraChangesFrame() throws IOException {
        var items = List.of(new Item("Куб", cube()));
        int[] before = renderer.render(items, camera, 320, 240, options).pixels.clone();
        camera.orbit(50, 20);
        Frame after = renderer.render(items, camera, 320, 240, options);
        assertFalse(Arrays.equals(before, after.pixels));
    }

    @Test
    void frameKeepsOriginalIndices() throws IOException {
        Item hidden = new Item("Первый", cube());
        hidden.visible = false;
        Item visible = new Item("Второй", cube());
        Frame frame = renderer.render(List.of(hidden, visible), camera, 320, 240, options);
        assertEquals(320 * 240, frame.pixels.length);
        assertEquals(-1, frame.objects[0]);
        assertEquals(-1, frame.faces[0]);
        int count = 0;
        for (int p = 0; p < frame.pixels.length; p++) {
            if (frame.objects[p] == -1) continue;
            assertEquals(1, frame.objects[p]);
            assertTrue(frame.faces[p] >= 0 && frame.faces[p] < 6);
            assertNotEquals(0, frame.pixels[p]);
            count++;
        }
        assertTrue(count > 0);
    }
}
