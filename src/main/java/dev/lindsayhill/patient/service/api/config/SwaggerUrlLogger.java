package dev.lindsayhill.patient.service.api.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Logs the Swagger UI URL inside a bordered box once the application has started, so it is easy to
 * find in the startup logs and can be clicked to open. Runs last so it is not buried under the FHIR
 * data load logs.
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
@RequiredArgsConstructor
@Slf4j
public class SwaggerUrlLogger implements ApplicationRunner {

  private static final String DEFAULT_SWAGGER_UI_PATH = "/swagger-ui.html";
  private static final String SWAGGER_UI_INDEX_PATH = "/swagger-ui/index.html";
  private static final int PADDING = 2;

  private final Environment environment;

  @Override
  public void run(ApplicationArguments args) {
    log.info(buildBanner("Swagger UI: " + buildSwaggerUrl()));
  }

  String buildSwaggerUrl() {
    String port =
        environment.getProperty(
            "local.server.port", environment.getProperty("server.port", "5014"));
    String contextPath = environment.getProperty("server.servlet.context-path", "");
    if (contextPath.endsWith("/")) {
      contextPath = contextPath.substring(0, contextPath.length() - 1);
    }
    String swaggerUiPath =
        environment.getProperty("springdoc.swagger-ui.path", DEFAULT_SWAGGER_UI_PATH);
    if (DEFAULT_SWAGGER_UI_PATH.equals(swaggerUiPath)) {
      // The default path only redirects to the index page, so link to it directly
      swaggerUiPath = SWAGGER_UI_INDEX_PATH;
    }
    if (!swaggerUiPath.startsWith("/")) {
      swaggerUiPath = "/" + swaggerUiPath;
    }
    return "http://localhost:" + port + contextPath + swaggerUiPath;
  }

  private static String buildBanner(String message) {
    String horizontal = StringUtils.repeat('═', message.length() + PADDING * 2);
    String padding = StringUtils.repeat(' ', PADDING);
    // Leading newline so the box is not shifted by the log line prefix
    return String.join(
        System.lineSeparator(),
        "",
        "╔" + horizontal + "╗",
        "║" + padding + message + padding + "║",
        "╚" + horizontal + "╝");
  }
}
