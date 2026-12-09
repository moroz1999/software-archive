package com.archive.backend.hardware.app;

import com.archive.backend.hardware.domain.Platform;
import com.archive.backend.shared.domain.Language;

public record ListHardwareQuery(Platform platform, Language language) {}
