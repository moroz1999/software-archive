package com.archive.backend.shared.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springdoc.core.configuration.SpringDocConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class OpenApiConfigTest {

    @Test
    void allowsCommandLineContextToStartWithoutWebServer() {
        new ApplicationContextRunner()
                .withUserConfiguration(OpenApiConfig.class)
                .withConfiguration(AutoConfigurations.of(SpringDocConfiguration.class))
                .run(context -> assertThat(context).hasNotFailed());
    }
}
