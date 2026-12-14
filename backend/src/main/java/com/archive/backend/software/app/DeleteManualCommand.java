package com.archive.backend.software.app;

import com.archive.backend.software.domain.ManualId;
import com.archive.backend.software.domain.SoftwareId;
import com.archive.backend.user.domain.Actor;

public record DeleteManualCommand(Actor actor, SoftwareId softwareId, ManualId manualId) {}
