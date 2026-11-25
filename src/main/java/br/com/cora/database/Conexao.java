package br.com.cora.database;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Única classe responsável por abrir conexões JDBC com o PostgreSQL.
 * <p>
 * Como funciona:
 * 1. Lê "database/db.properties" do classpath (src/main/resources) — separar
 *    os parâmetros em arquivo evita compilar host/senha dentro do código.
 * 2. Extrai db.url (URL JDBC: jdbc:postgresql://host:porta/banco), user e password.
 * 3. DriverManager.getConnection() carrega o driver apropriado
 *    (org.postgresql.Driver, incluído via Maven no pom.xml) e abre a conexão.
 * <p>
 * Tratamento de erros: se o arquivo não existir, lança FileNotFoundException
 * com mensagem clara. Erros de rede/credenciais viram SQLException, que é
 * propagada (throws) para quem chamou — cada controller decide como avisar
 * o usuário. Se alguma chave faltar no properties (db.url, user ou password),
 * a falha é reportada com mensagem explícita informando qual chave está
 * ausente — em vez de um NullPointerException opaco vindo do DriverManager.
 */
public class Conexao {

    /**
     * Abre uma NOVA conexão a cada chamada (sem pool de conexões — para o
     * escopo do projeto, uma conexão por operação é suficiente e evita
     * vazamento, pois todos os DAOs usam try-with-resources).
     *
     * @throws IOException   se db.properties não for encontrado/legível
     * @throws SQLException  se a conexão falhar (host off, senha errada,
     *                        banco inexistente, driver ausente...)
     */
    public static Connection conectar() throws IOException, SQLException {

        Properties propriedades = new Properties();

        try (InputStream arquivo = Conexao.class
                .getClassLoader()
                .getResourceAsStream("database/db.properties")) {

            if (arquivo == null) {
                throw new FileNotFoundException(
                    "Arquivo db.properties não encontrado."
                );
            }

            propriedades.load(arquivo);
        }

        String url = propriedades.getProperty("db.url");
        String usuario = propriedades.getProperty("user");
        String senha = propriedades.getProperty("password");

        // Validação das chaves antes de chamar o DriverManager: se uma delas
        // faltar, getProperty devolve null e getConnection(null, ...) geraria
        // apenas um NullPointerException sem contexto. Aqui o erro sai com
        // o nome da chave faltando — falha de CONFIGURAÇÃO (IllegalArgumentException,
        // unchecked: é erro de quem montou o ambiente, não de runtime do sistema).
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException(
                "Chave 'db.url' ausente ou vazia em database/db.properties."
            );
        }

        if (usuario == null || usuario.isBlank()) {
            throw new IllegalArgumentException(
                "Chave 'user' ausente ou vazia em database/db.properties."
            );
        }

        if (senha == null) {
            throw new IllegalArgumentException(
                "Chave 'password' ausente em database/db.properties."
            );
        }

        return DriverManager.getConnection(url, usuario, senha);
    }
}