package com.cgvsu;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.File;

public class Simple3DViewer extends Application {
    @Override
    public void start(Stage stage) {
        GuiController controller = new GuiController(stage);
        Scene scene = new Scene(controller.createWindow(), 1100, 720);
        stage.setTitle("Просмотр 3D-моделей");
        stage.setMinWidth(840);
        stage.setMinHeight(580);
        stage.setScene(scene);
        stage.show();

        for (String name : getParameters().getRaw()) {
            controller.loadFile(new File(name));
        }
    }
}
