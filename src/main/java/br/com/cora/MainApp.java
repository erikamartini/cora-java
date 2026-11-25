package br.com.cora;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Ponto de entrada do sistema (JavaFX).
 * <p>
 * A classe estende Application: o JavaFX chama start(Stage) no JavaFX
 * Application Thread (a "main thread" da interface). Aqui:
 * 1. Carrega Login.fxml via FXMLLoader — é o FXML que instancia o
 *    LoginController declarado em fx:controller;
 * 2. Cria a Scene (janela 1000x650) e exibe o Stage.
 * <p>
 * Do login em diante, a navegação entre telas é feita pelos próprios
 * controllers, trocando a Scene do Stage (veja LoginController.entrar()).
 * Execução: mvn javafx:run (plugin javafx-maven-plugin do pom.xml).
 */
public class MainApp extends Application {

    @Override
    public void start(Stage stage) throws Exception {

        FXMLLoader loader = new FXMLLoader(
            getClass().getResource("/br/com/cora/view/Login.fxml")
        );

        Scene scene = new Scene(loader.load(), 1000, 650);

        stage.setTitle("CORA | Sistema de Gestão");
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}