package com.archive.backend.shared.domain.file;

import java.io.IOException;
import java.io.InputStream;

/** Where the bytes of an uploaded file are read from, as many times as needed, never held whole in memory. */
@FunctionalInterface
public interface FileContent {

    InputStream open() throws IOException;
}
