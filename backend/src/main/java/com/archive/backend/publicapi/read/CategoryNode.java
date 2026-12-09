package com.archive.backend.publicapi.read;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** A category of the tree with its titles in every language and its subcategories, in their order. */
public record CategoryNode(UUID id, Map<String, String> names, List<CategoryNode> children) {}
