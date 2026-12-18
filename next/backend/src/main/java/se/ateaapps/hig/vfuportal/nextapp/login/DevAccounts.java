package se.ateaapps.hig.vfuportal.nextapp.login;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.jdbc.core.simple.JdbcClient;

import javax.sql.DataSource;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "vfu.dev.accounts", havingValue = "true")
class DevAccounts {
    @Bean
    ApplicationRunner createDevAccounts(JdbcClient jdbc, DataSource dataSource) {
        return args -> {
            jdbc.sql("""
                INSERT INTO portal_accounts (email, role, password_hash)
                VALUES ('student@example.test', 'STUDENT', :studentHash),
                       ('student-demo@example.test', 'STUDENT', :studentHash),
                       ('admin@example.test', 'ADMIN', :adminHash)
                ON CONFLICT DO NOTHING
                """)
                .param("studentHash", "1000:a45e8436fcdb51617e48bd6c313ccd62ae0b4c5f57b58d67:6e70d36c77ebc6491c3039e4e8939b724ee1b45a784e5949")
                .param("adminHash", "1000:a03ea2ed0b59501be1e07dd9b472ffddaacd11e8b8ac9ee8:c92e650e477cd5c1d94269fbd113d798a98c317651492633")
                .update();
            new ResourceDatabasePopulator(new ClassPathResource("db/dev/student_fixtures.sql")).execute(dataSource);
        };
    }
}
