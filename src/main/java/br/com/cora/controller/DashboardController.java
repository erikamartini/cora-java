package br.com.cora.controller;

import br.com.cora.model.Usuario;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

public class DashboardController {

    @FXML
    private Label nomeUsuario;

    public void setUsuario(Usuario usuario) {
        if (usuario != null) {
            nomeUsuario.setText(usuario.getNome());
        }
    }
}