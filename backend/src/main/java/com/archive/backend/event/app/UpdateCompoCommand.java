package com.archive.backend.event.app;

import com.archive.backend.event.domain.EventId;
import com.archive.backend.event.domain.compo.CompoId;
import com.archive.backend.event.domain.compo.CompoTitle;
import com.archive.backend.event.domain.compo.CompoType;
import com.archive.backend.event.domain.compo.ResultsUrl;
import com.archive.backend.user.domain.Actor;
import org.jspecify.annotations.Nullable;

public record UpdateCompoCommand(
        Actor actor,
        EventId event,
        CompoId compo,
        CompoTitle title,
        @Nullable CompoType type,
        @Nullable ResultsUrl resultsUrl) {}
