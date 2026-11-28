package com.archive.backend.comment.infra;

import com.archive.backend.comment.domain.EditWindow;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** The edit window of comments from the settings. */
@Configuration
@EnableConfigurationProperties(CommentsProperties.class)
public class CommentsConfig {

    @Bean
    public EditWindow editWindow(CommentsProperties properties) {
        return new EditWindow(properties.editWindow());
    }
}
