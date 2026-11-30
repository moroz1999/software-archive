package com.archive.backend.software.read;

import java.util.UUID;

/** Software found by its title, with the name of its platform to tell works of one title apart. */
public record FoundSoftware(UUID id, String title, String platform) {}
