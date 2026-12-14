package com.cgvsu.objreader;

import com.cgvsu.interfaces.ModelIO;
import com.cgvsu.math.Mat4;
import com.cgvsu.math.Vec3;
import com.cgvsu.model.Model;
import com.cgvsu.model.Model.Corner;
import com.cgvsu.model.Model.UV;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

// Простой вариант для cube.obj. Поддерживаем v, vt и f с положительными индексами.
public class ObjIO implements ModelIO {
    @Override
    public Model read(BufferedReader input) throws IOException {
        List<Vec3> points = new ArrayList<>();
        List<UV> uv = new ArrayList<>();
        List<List<Corner>> faces = new ArrayList<>();
        String line;
        int number = 0;
        while ((line = input.readLine()) != null) {
            number++;
            String[] words = line.strip().split("\\s+");
            try {
                switch (words[0]) {
                    case "v" ->
                            points.add(
                                    new Vec3(
                                            Double.parseDouble(words[1]),
                                            Double.parseDouble(words[2]),
                                            Double.parseDouble(words[3])));
                    case "vt" ->
                            uv.add(
                                    new UV(
                                            Double.parseDouble(words[1]),
                                            Double.parseDouble(words[2])));
                    case "f" -> {
                        if (words.length < 4)
                            throw new IOException("Слишком короткая грань в строке " + number);
                        List<Corner> face = new ArrayList<>();
                        for (int i = 1; i < words.length; i++) {
                            String[] parts = words[i].split("/", -1);
                            int vertex = index(parts[0], points.size());
                            int texture = parts.length == 1 ? -1 : index(parts[1], uv.size());
                            face.add(new Corner(vertex, texture));
                        }
                        faces.add(face);
                    }
                }
            } catch (NumberFormatException | IndexOutOfBoundsException e) {
                throw new IOException("Ошибка в строке " + number, e);
            }
        }
        if (faces.isEmpty()) throw new IOException("Нет граней");
        return new Model(points, uv, faces);
    }

    private int index(String text, int size) {
        int value = Integer.parseInt(text);
        if (value < 1 || value > size) throw new IndexOutOfBoundsException();
        return value - 1;
    }

    @Override
    public void write(Writer output, Model model, Mat4 matrix) throws IOException {
        for (Vec3 point : model.vertices()) {
            Vec3 v = matrix.point(point);
            output.write("v " + v.x() + " " + v.y() + " " + v.z() + "\n");
        }
        for (UV uv : model.uv()) output.write("vt " + uv.u() + " " + uv.v() + "\n");
        for (List<Corner> face : model.faces()) {
            output.write("f");
            for (Corner c : face) {
                output.write(" " + (c.vertex() + 1));
                if (c.texture() >= 0) output.write("/" + (c.texture() + 1));
            }
            output.write("\n");
        }
    }
}
