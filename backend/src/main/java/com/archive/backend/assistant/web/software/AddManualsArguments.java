package com.archive.backend.assistant.web.software;

import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** The arguments of add_manuals: the files of another site, each under the name the plan gives or the site's. */
public record AddManualsArguments(UUID softwareId, List<File> files) {

    public record File(String url, @Nullable String fileName) {}
}
