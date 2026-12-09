package com.archive.backend.publicapi.app;

import com.archive.backend.group.domain.GroupId;

/** One group for an outside reader. */
public record GetPublicGroupQuery(GroupId id) {}
