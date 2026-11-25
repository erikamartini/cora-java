package br.com.cora.controller;

import java.io.IOException;
import java.sql.SQLException;

import br.com.cora.dao.UsuarioDAO;
import br.com.cora.model.Usuario;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

/**
 * Controller da tela de login (Login.fxml).
 * <p>
 * O FXML declara fx:controller="br.com.cora.controller.LoginController" e
 * cada campo tem um fx:id (campoUsuario, campoSenha, mensagem) que o FXMLLoader
 * injeta nos atributos @FXML — é assim que o JavaFX conecta o XML à classe.
 * O método entrar() é ligado ao botão via onAction no FXML.
 * <p>
 * Fluxo do login: lê os campos → valida localmente → chama UsuarioDAO.autenticar()
 * (que usa BCrypt) → em caso de sucesso troca a Scene do Stage para o Dashboard
 * e passa o objeto Usuario autenticado ao novo controller — é assim que o
 * "usuário logado" circula pela aplicação.
 */
public class LoginController {

    @FXML
    private TextField campoUsuario;

    @FXML
    private PasswordField campoSenha;

    @FXML
    private Label mensagem;

    @FXML
    private void entrar() {

        String email = campoUsuario.getText();
        String senha = campoSenha.getText();

        if (email == null || email.isBlank()
                || senha == null || senha.isEmpty()) {

            mensagem.setText("Preencha o e-mail e a senha.");
            return;
        }

        try {

            // Autenticação no banco (BCrypt dentro do UsuarioDAO).
            // Qualquer falha de SQL/conexão cai no catch abaixo.
            UsuarioDAO dao = new UsuarioDAO();
            Usuario usuario = dao.autenticar(email, senha);

            if (usuario == null) {
                mensagem.setText("E-mail ou senha inválidos.");
                return;
            }

            FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/br/com/cora/view/Dashboard.fxml")
            );

            Parent painel = loader.load();

            DashboardController controller = loader.getController();
            controller.setUsuario(usuario);

            Stage stage = (Stage) campoUsuario.getScene().getWindow();

            stage.setScene(new Scene(painel, 1000, 650));
            stage.setTitle("CORA | Painel principal");

        } catch (SQLException | IOException e) {

            // Tratamento de exceção VERIFICADA: SQLException (banco) e IOException
            // (db.properties) podem ocorrer em autenticar(). A mensagem ao usuário
            // é genérica e amigável; o stack trace fica no console para depuração.
            e.printStackTrace();
            mensagem.setText(
                "Não foi possível realizar o acesso. Verifique a conexão."
            );
        }
    }
}