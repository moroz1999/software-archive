package com.archive.backend.software.web.dto;

import java.util.List;
import java.util.UUID;

/** Every manual in its new order. */
public record ManualOrderDto(List<UUID> order) {}
