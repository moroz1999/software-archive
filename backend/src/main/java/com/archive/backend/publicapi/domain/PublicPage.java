package com.archive.backend.publicapi.domain;

import com.archive.backend.shared.domain.ddd.ValueObject;
import com.archive.backend.shared.domain.error.InvalidValueException;

/**
 * A page of a list of the public API: its number, from 0, and how many entries it holds, at most {@link #MAX_SIZE}, so
 * that no outside reader can ask the whole archive at once (docs/features/public-api.md).
 */
@ValueObject
public record PublicPage(int number, int size) {

    public static final int DEFAULT_SIZE = 50;
    public static final int MAX_SIZE = 100;

    public PublicPage {
        if (number < 0) {
            throw new InvalidValueException("page.number-invalid", "A page number is never negative.");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new InvalidValueException("page.size-invalid", "A page holds from 1 to " + MAX_SIZE + " entries.");
        }
    }
}
