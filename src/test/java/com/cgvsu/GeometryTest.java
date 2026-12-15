package com.cgvsu;

import static org.junit.jupiter.api.Assertions.*;

import com.cgvsu.math.*;
import com.cgvsu.model.*;
import com.cgvsu.model.Model.*;
import com.cgvsu.render_engine.*;

import org.junit.jupiter.api.Test;

import java.util.*;

class GeometryTest {
    private static Model polygon(boolean concave) {
        List<Vec3> v =
                new ArrayList<>(List.of(Vec3.ZERO, new Vec3(1, 0, 0), new Vec3(1, 1, 0), Vec3.UP));
        if (concave) v.add(3, new Vec3(.5, .25, 0));
        List<Corner> corners = new ArrayList<>();
        for (int i = 0; i < v.size(); i++) corners.add(new Corner(i, 0));
        return new Model(v, List.of(new UV(0, 1)), List.of(corners));
    }

    final Item square = new Item("quad", polygon(false));

    @Test
    void creaseAndSmoothNormals() {
        var a = new Corner(0, -1);
        var b = new Corner(1, -1);
        var c = new Corner(2, -1);
        var d = new Corner(3, -1);
        var faces = List.of(List.of(a, b, c), List.of(b, a, d));
        Vec3 x = new Vec3(1, 0, 0);
        var sharp =
                new Geometry(
                        new Model(
                                List.of(Vec3.ZERO, x, Vec3.UP, new Vec3(0, 0, 1)),
                                List.of(),
                                faces));
        assertEquals(0, sharp.normalAt(0, 0).dot(sharp.normalAt(0, 1)), 1e-8);
        var smooth =
                new Geometry(
                        new Model(
                                List.of(Vec3.ZERO, x, Vec3.UP, new Vec3(0, -1, .3)),
                                List.of(),
                                faces));
        assertEquals(1, smooth.normalAt(0, 0).dot(smooth.normalAt(0, 1)), 1e-8);
    }

    @Test
    void concaveFace() {
        var g = new Geometry(polygon(true));
        assertEquals(3, g.triangles.size());
        for (Vec3 n : g.normals) assertEquals(1, n.z(), 1e-8);
    }

    @Test
    void uvPreserved() {
        assertEquals(2, new Geometry(square.model()).triangles.size());
        for (var t : new Geometry(square.model()).triangles) assertEquals(0, t.c().texture());
    }
}
