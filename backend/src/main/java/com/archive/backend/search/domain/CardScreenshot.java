package com.archive.backend.search.domain;

import com.archive.backend.shared.domain.ddd.ValueObject;
import java.util.UUID;

/**
 * A screenshot a card of software shows, kept in its search document: its id and the code of its format, all its picture
 * is served under (docs/features/screenshots.md#card).
 */
@ValueObject
public record CardScreenshot(UUID id, String format) {}
