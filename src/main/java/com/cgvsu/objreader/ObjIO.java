package com.cgvsu.objreader;

import com.cgvsu.interfaces.ModelIO;
import com.cgvsu.math.Mat4;
import com.cgvsu.math.Vec3;
import com.cgvsu.model.Geometry;
import com.cgvsu.model.Model;
import com.cgvsu.model.Model.*;

import java.io.*;
import java.nio.charset.*;
import java.nio.file.*;
import java.util.*;

public final class ObjIO implements ModelIO {
    private static double number(String s) {
        double v = Double.parseDouble(s);
        if (!Double.isFinite(v) || Math.abs(v) > 1e12)
            throw new IllegalArgumentException("Недопустимая координата");
        return v;
    }

    private record Reference(int value, int line, int type) {}

    private static int index(String s, int size, int line, int type, List<Reference> pending) {
        int n = Integer.parseInt(s);
        if (n == 0 || n < -size)
            throw new IllegalArgumentException("Индекс за границами массива: " + s);
        // Положительный индекс может ссылаться на запись ниже по файлу.
        // Отрицательные индексы считаем от текущего конца списка.
        if (n > size) pending.add(new Reference(n, line, type));
        return n > 0 ? n - 1 : size + n;
    }

    // В строке f каждая вершина записана как v, v/vt, v//vn или v/vt/vn.
    private static List<Corner> readFace(
            String[] words,
            int vertexCount,
            int uvCount,
            int normalCount,
            int line,
            List<Reference> pending) {
        if (words.length < 4) throw new IllegalArgumentException("У грани меньше трёх вершин");
        List<Corner> face = new ArrayList<>();
        for (int i = 1; i < words.length; i++) {
            String[] parts = words[i].split("/", -1);
            if (parts.length > 3 || parts[parts.length - 1].isEmpty())
                throw new IllegalArgumentException("Неверная запись грани: " + words[i]);
            int vertex = index(parts[0], vertexCount, line, 0, pending);
            int texture = -1;
            if (parts.length > 1 && !parts[1].isEmpty()) {
                texture = index(parts[1], uvCount, line, 1, pending);
            }
            if (parts.length == 3) index(parts[2], normalCount, line, 2, pending);
            face.add(new Corner(vertex, texture));
        }
        return face;
    }

    @Override
    public Model read(BufferedReader in) throws IOException {
        List<Vec3> vertices = new ArrayList<>();
        List<UV> uv = new ArrayList<>();
        List<List<Corner>> faces = new ArrayList<>();
        var pending = new ArrayList<Reference>();
        int normals = 0, lineNo = 0;
        String line;
        while ((line = in.readLine()) != null) {
            lineNo++;
            int comment = line.indexOf('#');
            if (comment >= 0) line = line.substring(0, comment);
            String[] w = line.replace("\uFEFF", "").strip().split("\\s+");
            try {
                switch (w[0]) {
                    case "v" -> vertices.add(new Vec3(number(w[1]), number(w[2]), number(w[3])));
                    case "vt" -> uv.add(new UV(number(w[1]), w.length > 2 ? number(w[2]) : 0));
                    case "vn" -> {
                        for (int i = 1; i <= 3; i++) number(w[i]);
                        normals++; // При подготовке заново вычисляем нормали по геометрии.
                    }
                    case "f" ->
                            faces.add(
                                    readFace(
                                            w,
                                            vertices.size(),
                                            uv.size(),
                                            normals,
                                            lineNo,
                                            pending));
                }
            } catch (NumberFormatException | IndexOutOfBoundsException e) {
                throw new IllegalArgumentException(
                        "Строка " + lineNo + ": проверьте числа и количество координат");
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Строка " + lineNo + ": " + e.getMessage());
            }
        }
        int[] counts = {vertices.size(), uv.size(), normals};
        for (var ref : pending)
            if (ref.value() > counts[ref.type()])
                throw new IllegalArgumentException(
                        "Строка " + ref.line() + ": индекс за границами массива: " + ref.value());
        if (faces.isEmpty()) throw new IllegalArgumentException("В OBJ нет полигонов (строк f)");
        return new Model(vertices, uv, faces);
    }

    @Override
    public void write(Writer out, Model model, Mat4 matrix) throws IOException {
        if (model.faces().isEmpty())
            throw new IllegalArgumentException("Нечего сохранять. Верните хотя бы одну грань.");
        out.write("# Vertex Studio\n");
        ArrayList<Vec3> points = new ArrayList<>();
        for (Vec3 v : model.vertices()) points.add(matrix.point(v));
        Model transformed = new Model(points, model.uv(), model.faces());
        Geometry mesh = new Geometry(transformed);
        for (Vec3 v : transformed.vertices()) {
            out.write("v " + v.x() + " " + v.y() + " " + v.z() + "\n");
        }
        for (var uv : model.uv()) out.write("vt " + uv.u() + " " + uv.v() + "\n");
        // На ребре куба одна вершина принадлежит разным плоским граням.
        // Сохраняем нормаль каждого угла в том же порядке, что и углы граней.
        for (int i = 0; i < model.faces().size(); i++) {
            for (var corner : model.faces().get(i)) {
                Vec3 n = mesh.normalAt(corner.vertex(), i);
                out.write("vn " + n.x() + " " + n.y() + " " + n.z() + "\n");
            }
        }
        int normalIndex = 1;
        for (var face : model.faces()) {
            out.write("f");
            for (var c : face) {
                int vertex = c.vertex() + 1;
                String uv = "";
                if (c.texture() >= 0) uv = Integer.toString(c.texture() + 1);
                out.write(" " + vertex + "/" + uv + "/" + normalIndex);
                normalIndex++;
            }
            out.write("\n");
        }
    }
}
