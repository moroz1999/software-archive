package com.archive.backend.software.app;

import com.archive.backend.shared.domain.Language;
import com.archive.backend.software.domain.SoftwareReferencePhrase;

public record LookupSoftwareTitlesQuery(SoftwareReferencePhrase phrase, Language language) {}
