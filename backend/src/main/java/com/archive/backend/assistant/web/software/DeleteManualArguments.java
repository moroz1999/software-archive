package com.archive.backend.assistant.web.software;

import java.util.UUID;

/** The arguments of delete_manual. */
public record DeleteManualArguments(UUID softwareId, UUID manualId) {}
