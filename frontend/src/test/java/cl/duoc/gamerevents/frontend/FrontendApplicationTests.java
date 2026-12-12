package cl.duoc.gamerevents.frontend;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mockStatic;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

@SpringBootTest
class FrontendApplicationTests {

    @Autowired
    ApplicationContext contexto;

    @Test
    void elContextoDeSpringSeCarga() {
        assertNotNull(contexto.getBean(FrontendApplication.class));
    }

    @Test
    void mainIniciaLaAplicacion() {
        String[] args = {};
        try (MockedStatic<SpringApplication> spring = mockStatic(SpringApplication.class)) {
            FrontendApplication.main(args);
            spring.verify(() -> SpringApplication.run(FrontendApplication.class, args));
        }
    }
}
