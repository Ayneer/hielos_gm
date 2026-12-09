package co.hielosgm;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.boot.web.server.reactive.context.ReactiveWebServerApplicationContext;
import org.springframework.context.ApplicationContext;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.util.ClassUtils;

/**
 * NFR-BE-001: the backend project starts as a reactive WebFlux application on Java 25.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(PostgresTestConfiguration.class)
class BackendStartupTests {

    @Autowired
    private ApplicationContext context;

    @Test
    @DisplayName("NFR-BE-001: the application context starts as a reactive web server")
    void startsAsReactiveWebApplication() {
        assertThat(context).isInstanceOf(ReactiveWebServerApplicationContext.class);
        assertThat(context.getBean(HielosGmApplication.class)).isNotNull();
    }

    @Test
    @DisplayName("NFR-BE-001: the embedded reactive server answers HTTP requests")
    void embeddedServerAnswersRequests() {
        int port = ((ReactiveWebServerApplicationContext) context).getWebServer().getPort();
        WebTestClient client = WebTestClient.bindToServer().baseUrl("http://localhost:" + port).build();

        // No endpoints exist yet, so an unknown route must be rejected by the running server.
        client.get().uri("/route-that-does-not-exist").exchange().expectStatus().isNotFound();
    }

    @Test
    @DisplayName("NFR-BE-001: the servlet stack is not on the classpath")
    void servletStackIsAbsent() {
        ClassLoader classLoader = getClass().getClassLoader();
        assertThat(ClassUtils.isPresent("org.springframework.web.servlet.DispatcherServlet", classLoader)).isFalse();
        assertThat(ClassUtils.isPresent("org.apache.catalina.startup.Tomcat", classLoader)).isFalse();
    }

    @Test
    @DisplayName("NFR-BE-001: the project runs on the Java 25 toolchain")
    void runsOnJava25() {
        assertThat(Runtime.version().feature()).isEqualTo(25);
    }
}
