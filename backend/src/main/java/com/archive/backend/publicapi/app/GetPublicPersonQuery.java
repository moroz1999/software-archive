package com.archive.backend.publicapi.app;

import com.archive.backend.author.domain.AuthorId;

/** One person for an outside reader. */
public record GetPublicPersonQuery(AuthorId id) {}
