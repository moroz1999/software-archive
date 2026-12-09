package com.archive.backend.publicapi.read;

import java.util.List;
import java.util.UUID;

/**
 * Who is credited on software or a release, as stored: a {@code person} under their main name, a {@code group} or a
 * {@code label}, with the codes of their roles.
 */
public record Credit(String type, UUID id, String name, List<String> roles) {}
