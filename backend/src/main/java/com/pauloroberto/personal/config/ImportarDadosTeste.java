package com.pauloroberto.personal.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;

@Component
@Profile("test")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ImportarDadosTeste implements ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(ImportarDadosTeste.class);

    private final DataSource dataSource;
    private final JdbcTemplate jdbc;
    private final boolean importar;

    public ImportarDadosTeste(
            DataSource dataSource,
            @Value("${app.dados-teste.importar:false}") boolean importar
    ) {
        this.dataSource = dataSource;
        this.jdbc = new JdbcTemplate(dataSource);
        this.importar = importar;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (!importar) {
            return;
        }
        Long total = jdbc.queryForObject("select count(*) from usuario", Long.class);
        if (total != null && total > 0) {
            logger.info("O H2 de testes já tem dados. A cópia do PostgreSQL não foi refeita.");
            return;
        }
        ClassPathResource script = new ClassPathResource("db/h2/dados-teste.sql");
        if (!script.exists()) {
            logger.info("Arquivo de dados de teste não encontrado. Nada foi importado.");
            return;
        }
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            ResourceDatabasePopulator populator = new ResourceDatabasePopulator(script);
            populator.setSqlScriptEncoding("UTF-8");
            populator.populate(connection);
            connection.commit();
        }
        reiniciarIdentidade("usuario");
        reiniciarIdentidade("ficha");
        reiniciarIdentidade("treino");
        reiniciarIdentidade("exercicio");
        Long usuarios = jdbc.queryForObject("select count(*) from usuario", Long.class);
        logger.info("Dados de teste importados para o H2. Usuários: {}.", usuarios);
    }

    private void reiniciarIdentidade(String tabela) {
        Long maximo = jdbc.queryForObject("select max(id) from " + tabela, Long.class);
        long proximo = (maximo == null ? 0 : maximo) + 1;
        jdbc.execute("alter table " + tabela + " alter column id restart with " + proximo);
    }
}
