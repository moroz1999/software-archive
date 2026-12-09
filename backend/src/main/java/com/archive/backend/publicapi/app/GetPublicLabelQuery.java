package com.archive.backend.publicapi.app;

import com.archive.backend.label.domain.LabelId;

/** One label for an outside reader. */
public record GetPublicLabelQuery(LabelId id) {}
