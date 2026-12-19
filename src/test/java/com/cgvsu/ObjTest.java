package com.cgvsu;

import static org.junit.jupiter.api.Assertions.*;

import com.cgvsu.math.*;
import com.cgvsu.objreader.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

class ObjTest {
    final ObjFiles files = new ObjFiles(new ObjIO());
    static final String V = "v 0 0 0\nv 1 0 0\nv 1 1 0\nv 0 1 0\nvt 0 1\nvn 0 0 1\n";

    @Test
    void faceFormats() {
        var m = files.read(V + "  f 1 2/1 -2//1 -1/1/1 # quad");
        assertEquals(3, m.faces().getFirst().getLast().vertex());
        assertEquals(-1, m.faces().getFirst().get(2).texture());
    }

    @Test
    void badFiles() {
        for (String line :
                new String[] {
                    "f 0 1 2", "f 1 2", "f 1 2 5", "v NaN 0 0", "f 1 2 3/2", "f 1 2 3//4", "v 4"
                })
            assertTrue(
                    assertThrows(IllegalArgumentException.class, () -> files.read(V + line))
                            .getMessage()
                            .contains("7:"));
    }

    @Test
    void exampleCube() throws Exception {
        try (var in = getClass().getResourceAsStream("cube.obj")) {
            var cube =
                    files.read(
                            new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
            assertEquals(8, cube.vertices().size());
            assertEquals(6, cube.faces().size());
            assertTrue(cube.hasTextureCoordinates());
            assertEquals(12, new com.cgvsu.model.Geometry(cube).triangles.size());
        }
    }

    @Test
    void roundTrip(@TempDir Path temp) throws Exception {
        var m = files.read(V + "f 1/1 2/1 3/1 4/1");
        Path file = temp.resolve("куб.obj");
        files.save(file, m, Mat4.translate(Vec3.ZERO));
        assertEquals(m, files.read(file));
        files.save(file, m, Mat4.translate(Vec3.ONE));
        assertEquals(Vec3.ONE, files.read(file).vertices().getFirst());
    }

    @Test
    void exportSharpEdge(@TempDir Path temp) throws Exception {
        var model = files.read(V + "v 0 0 1\nf 1 2 3\nf 2 1 5");
        Path file = temp.resolve("edge.obj");
        files.save(file, model, Mat4.identity());
        String text = java.nio.file.Files.readString(file);
        assertTrue(text.contains("f 1//1 2//2 3//3"));
        assertTrue(text.contains("f 2//4 1//5 5//6"));
        assertEquals(model, files.read(file));
    }
}
