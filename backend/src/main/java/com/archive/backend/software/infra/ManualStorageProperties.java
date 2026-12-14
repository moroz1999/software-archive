package com.archive.backend.software.infra;

import java.nio.file.Path;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Where the files of manuals are kept outside the database: business data, backed up with it. */
@ConfigurationProperties("manuals")
public record ManualStorageProperties(String storagePath) {

    public Path folder() {
        return Path.of(storagePath).toAbsolutePath().normalize();
    }
}
