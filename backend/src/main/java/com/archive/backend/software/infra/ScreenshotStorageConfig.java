package com.archive.backend.software.infra;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({
    ScreenshotStorageProperties.class,
    ReleaseArchiveStorageProperties.class,
    ManualStorageProperties.class,
    ReleaseFileParserProperties.class
})
public class ScreenshotStorageConfig {

    /** The drawings of native screenshots, cleared of those of another version of the renderers on start. */
    @Bean
    ScreenshotRenders screenshotRenders(ScreenshotStorageProperties properties) {
        ScreenshotRenders renders = new ScreenshotRenders(properties.renders(), ScreenshotRenders.VERSION);
        renders.clearOutdated();
        return renders;
    }
}
