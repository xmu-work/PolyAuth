package com.polyauth.architecture;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 校验后端技术栈限定在课程要求范围内：
 * Spring MVC、Spring WebFlux、Spring Data JPA、Spring Data MongoDB、
 * Spring Data R2DBC、Spring Cache、Spring Security。
 *
 * <p>Redis 仅作为 Spring Cache 的运行时缓存后端；Lombok、CloneFactory、Jackson
 * 仅作为编译期/序列化支撑组件，不引入其他 Web 框架、ORM、持久化或安全框架。
 */
class TechStackConstraintTest {

    private static final List<String> REQUIRED_STARTERS = List.of(
            "spring-boot-starter-web",
            "spring-boot-starter-webflux",
            "spring-boot-starter-data-jpa",
            "spring-boot-starter-data-mongodb",
            "spring-boot-starter-data-r2dbc",
            "spring-boot-starter-cache",
            "spring-boot-starter-security"
    );

    private static final List<String> FORBIDDEN_TECHNOLOGIES = List.of(
            "mybatis",
            "mybatis-spring-boot-starter",
            "spring-boot-starter-jooq",
            "jooq",
            "spring-boot-starter-thymeleaf",
            "struts2",
            "spring-boot-starter-data-neo4j",
            "spring-boot-starter-data-elasticsearch",
            "spring-boot-starter-graphql",
            "hibernate-reactive",
            "quarkus",
            "micronaut",
            "jjwt",
            "druid",
            "spring-boot-starter-aop",
            "aspectjweaver"
    );

    @Test
    @DisplayName("pom 引入七项 Spring 技术栈依赖")
    void pomContainsAllRequiredSpringStarters() throws IOException {
        String pom = Files.readString(backendRoot().resolve("pom.xml"), StandardCharsets.UTF_8);
        assertThat(REQUIRED_STARTERS)
                .as("必需 Spring 技术栈 starter")
                .allSatisfy(starter -> assertThat(pom).contains("<artifactId>" + starter + "</artifactId>"));
        assertThat(pom).contains("<artifactId>r2dbc-mysql</artifactId>");
    }

    @Test
    @DisplayName("pom 不引入其他 Web、ORM 或持久化框架")
    void pomDoesNotContainAlternativeTechnologies() throws IOException {
        String pom = Files.readString(backendRoot().resolve("pom.xml"), StandardCharsets.UTF_8)
                .toLowerCase();
        assertThat(FORBIDDEN_TECHNOLOGIES)
                .as("不应出现的技术栈")
                .allSatisfy(technology -> assertThat(pom).doesNotContain(technology));
    }

    @Test
    @DisplayName("源码不直接使用限定技术栈之外的 API")
    void sourceCodeUsesOnlyAllowedTechnologies() throws IOException {
        List<String> forbiddenImports = List.of(
                "import org.springframework.jdbc",
                "import java.sql",
                "import org.springframework.data.redis",
                "import io.jsonwebtoken",
                "import org.aspectj",
                "import com.alibaba.druid"
        );
        Path sourceRoot = backendRoot().resolve("src");
        List<String> violations;
        try (var paths = Files.walk(sourceRoot)) {
            violations = paths
                    .filter(path -> path.toString().endsWith(".java"))
                    .filter(path -> !path.getFileName().toString()
                            .equals("TechStackConstraintTest.java"))
                    .filter(path -> {
                        try {
                            String content = Files.readString(path, StandardCharsets.UTF_8);
                            return forbiddenImports.stream().anyMatch(content::contains);
                        } catch (IOException exception) {
                            throw new IllegalStateException(exception);
                        }
                    })
                    .map(Path::toString)
                    .toList();
        }
        assertThat(violations)
                .as("直接使用限定技术栈之外 API 的源码文件")
                .isEmpty();
    }

    @Test
    @DisplayName("七项 Spring 技术栈均存在实际落地代码")
    void sevenSpringTechnologiesHaveConcreteUsages() throws IOException {
        Path main = backendRoot().resolve("src/main/java");
        String mvc = readAll(main.resolve("com/polyauth/api/shared/WebConfig.java"));
        assertThat(mvc).contains("WebMvcConfigurer");

        String controller = readAll(main.resolve("com/polyauth/api/openapi/OpenApiController.java"));
        assertThat(controller).contains("@RestController");

        String webfluxRoutes = readAll(main.resolve(
                "com/polyauth/service/fullpower/functional/FullpowerPermissionRoutes.java"));
        assertThat(webfluxRoutes).contains("RouterFunction");

        String webfluxHandler = readAll(main.resolve(
                "com/polyauth/service/fullpower/functional/FullpowerPermissionHandler.java"));
        assertThat(webfluxHandler).contains("Mono<ServerResponse>");

        String jpaRepository = readAll(main.resolve(
                "com/polyauth/infrastructure/persistence/structured/repository/IamUserRepository.java"));
        assertThat(jpaRepository).contains("JpaRepository");

        String mongoStore = readAll(main.resolve(
                "com/polyauth/infrastructure/persistence/mongo/MongoLogStore.java"));
        assertThat(mongoStore).contains("MongoTemplate");

        String r2dbcRepository = readAll(main.resolve(
                "com/polyauth/service/fullpower/repository/FullpowerPermissionReadRepository.java"));
        assertThat(r2dbcRepository).contains("DatabaseClient");

        String cacheConfig = readAll(main.resolve("com/polyauth/config/CacheConfiguration.java"));
        assertThat(cacheConfig).contains("@EnableCaching");
        String decision = readAll(main.resolve(
                "com/polyauth/service/structured/decision/DecisionService.java"));
        assertThat(decision).contains("@Cacheable");
        String dddUseCase = readAll(main.resolve(
                "com/polyauth/service/ddd/application/usecase/PermissionAccessUseCase.java"));
        assertThat(dddUseCase).contains("@Cacheable");

        String servletSecurity = readAll(main.resolve(
                "com/polyauth/config/SecurityConfiguration.java"));
        assertThat(servletSecurity).contains("SecurityFilterChain");
        assertThat(servletSecurity).contains("@EnableWebSecurity");
        String reactiveSecurity = readAll(main.resolve(
                "com/polyauth/service/fullpower/config/FullpowerSecurityConfiguration.java"));
        assertThat(reactiveSecurity).contains("SecurityWebFilterChain");
        assertThat(reactiveSecurity).contains("@EnableWebFluxSecurity");
    }

    private String readAll(Path path) throws IOException {
        return Files.readString(path, StandardCharsets.UTF_8);
    }

    private Path backendRoot() {
        Path workingDirectory = Path.of(System.getProperty("user.dir"));
        if (Files.isDirectory(workingDirectory.resolve("src/main/java"))) {
            return workingDirectory;
        }
        return workingDirectory.resolve("backend");
    }
}
