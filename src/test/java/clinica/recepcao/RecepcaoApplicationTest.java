package clinica.recepcao;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:recepcao-test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.sql.init.mode=always",
        "eureka.client.enabled=false",
        "security.jwt.secret=test-secret-that-is-at-least-32-bytes-long"
})
class RecepcaoApplicationTest {
    @Test void contextoSobe() { }
}
