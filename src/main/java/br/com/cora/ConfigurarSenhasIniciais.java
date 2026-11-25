package br.com.cora;

import java.io.Console;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Arrays;

import br.com.cora.dao.UsuarioDAO;

/**
 * Utilitário de linha de comando (não faz parte da interface gráfica) para
 * definir/redefinir senhas dos usuários já cadastrados no banco.
 * <p>
 * Usa System.console() (só funciona em terminal real — no IDE pode devolver
 * null, e o programa avisa e sai). readPassword() não ecoa os caracteres.
 * Demonstra três conceitos:
 * - Arrays.fill(senha, '\0') no finally: zero a memória da senha após o uso
 *   (higiene de segurança, já que String ficaria no pool até o GC);
 * - laço while até a senha e a confirmação coincidirem;
 * - delega a criptografia e o UPDATE ao UsuarioDAO.definirSenha().
 */
public class ConfigurarSenhasIniciais {

    public static void main(String[] args) throws SQLException, IOException {

        Console console = System.console();

        if (console == null) {
            System.out.println("Execute pelo terminal para ocultar as senhas.");
            return;
        }

        UsuarioDAO dao = new UsuarioDAO();

        int[] ids = {1, 2};

        for (int id : ids) {

            console.printf("%nConfigurando senha do usuario ID %d%n", id);

            boolean configurado = false;

            while (!configurado) {

                char[] senha = console.readPassword("Nova senha (minimo 8 caracteres): ");
                char[] confirmacao = console.readPassword("Confirme a senha: ");

                try {
                    if (senha.length < 8) {
                        console.printf("A senha deve ter pelo menos 8 caracteres.%n");
                        continue;
                    }

                    if (!Arrays.equals(senha, confirmacao)) {
                        console.printf("As senhas nao coincidem. Tente novamente.%n");
                        continue;
                    }

                    boolean atualizado = dao.definirSenha(
                        id,
                        new String(senha)
                    );

                    if (atualizado) {
                        console.printf("Senha configurada com sucesso.%n");
                        configurado = true;
                    } else {
                        console.printf("Usuario nao encontrado.%n");
                        return;
                    }

                } finally {
                    Arrays.fill(senha, '\0');
                    Arrays.fill(confirmacao, '\0');
                }
            }
        }

        console.printf("%nConfiguracao das senhas concluida.%n");
    }
}