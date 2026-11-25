
package br.com.cora;

import java.sql.Connection;

import br.com.cora.database.Conexao;

/**
 * Utilitário de verificação da conexão (entrega 2): abre uma conexão via
 * Conexao.conectar() e usa Connection.isValid(5) — testa se a conexão está
 * viva esperando até 5 segundos. Serve de prova rápida de que JDBC + driver
 * PostgreSQL + db.properties estão configurados, sem abrir a interface.
 * Não faz parte do fluxo do sistema (o MainApp é o ponto de entrada real).
 */
public class App {

    public static void main(String[] args) {

        try (Connection conexao = Conexao.conectar()) {

            if (conexao.isValid(5)) {
                System.out.println(
                    "Conexao com PostgreSQL realizada com sucesso!"
                );
            }

        } catch (Exception e) {
            // catch genérico (Exception) de propósito: aqui o objetivo é apenas
            // reportar QUALQUER falha sem encerrar o programa com stack cruel.
            System.out.println("Erro na conexao:");
            e.printStackTrace();
        }
    }
}
