package com.archive.backend.software.infra;

import com.archive.backend.hardware.domain.Platform;
import com.archive.backend.shared.domain.file.FileContent;
import com.archive.backend.software.domain.ExecutableFiles;
import com.archive.backend.software.domain.ReleaseArchiveUpload;
import com.archive.backend.software.domain.ReleaseFile;
import com.archive.backend.software.domain.ReleaseFileHash;
import com.archive.backend.software.domain.ReleaseFileId;
import com.archive.backend.software.domain.ReleaseFileName;
import com.archive.backend.software.domain.ReleaseFileStructureParser;
import com.archive.backend.software.infra.ReleaseArchiveReader.Entry;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Component
public class ReleaseFileTreeParser implements ReleaseFileStructureParser {

    private static final int BUFFER_SIZE = 8192;

    private final ReleaseFileParserProperties properties;
    private final List<ReleaseArchiveReader> readers;

    ReleaseFileTreeParser(ReleaseFileParserProperties properties, List<ReleaseArchiveReader> readers) {
        this.properties = properties;
        this.readers = List.copyOf(readers);
    }

    @Override
    public ReleaseFile parse(Platform platform, ReleaseArchiveUpload upload) {
        ReleaseFileName name = new ReleaseFileName(upload.fileName());
        try (InputStream input = new BufferedInputStream(upload.content().open())) {
            return parseFile(platform, name, input, 0, new ExpandedBytes(properties.maxExpandedBytes()));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read release file " + upload.fileName(), e);
        }
    }

    private ReleaseFile parseFile(
            Platform platform, ReleaseFileName name, InputStream input, int depth, ExpandedBytes expanded)
            throws IOException {
        boolean executable = ExecutableFiles.isExecutable(platform, name);
        ReleaseArchiveReader reader = executable ? null : ReleaseArchiveReader.of(readers, input);
        if (reader == null) {
            Digest digest = md5(input);
            return new ReleaseFile(newId(), name, digest.hash(), digest.size(), false, executable, false, List.of());
        }
        if (depth >= properties.maxContainerDepth()) {
            throw new IOException("Release file exceeds the archive nesting limit");
        }
        byte[] bytes = input.readAllBytes();
        ReleaseFileHash digest = hash(md5().digest(bytes));
        try {
            List<ReleaseFile> children = parseChildren(platform, bytes, reader, depth + 1, expanded);
            return new ReleaseFile(newId(), name, digest, (long) bytes.length, false, false, false, children);
        } catch (IOException | RuntimeException e) {
            if (depth > 0) {
                throw e;
            }
            return new ReleaseFile(newId(), name, digest, (long) bytes.length, false, false, true, List.of());
        }
    }

    private List<ReleaseFile> parseChildren(
            Platform platform, byte[] bytes, ReleaseArchiveReader reader, int depth, ExpandedBytes expanded)
            throws IOException {
        Map<String, ParsedNode> roots = new LinkedHashMap<>();
        reader.withEntries(bytes, entries -> {
            List<PendingEntry> pending = new ArrayList<>();
            for (Entry entry : entries) {
                ParsedNode node = add(roots, entry.path(), entry.directory());
                FileContent content = entry.content();
                if (content != null) {
                    pending.add(new PendingEntry(entry, content, node));
                }
            }
            // Consume all payloads in archive order so solid decoders never skip or replay an uncounted entry.
            for (PendingEntry item : pending) {
                try (InputStream input = new BufferedInputStream(
                        new EntryInputStream(item.content().open(), item.entry(), expanded))) {
                    ParsedNode node = item.node();
                    if (node == null || node.directory) {
                        input.transferTo(OutputStream.nullOutputStream());
                    } else {
                        node.file = parseFile(platform, node.name, input, depth, expanded);
                    }
                }
            }
        });
        return toFiles(roots);
    }

    private static List<ReleaseFile> toFiles(Map<String, ParsedNode> nodes) {
        List<ReleaseFile> files = new ArrayList<>(nodes.size());
        for (ParsedNode node : nodes.values()) {
            files.add(
                    node.directory
                            ? new ReleaseFile(
                                    newId(), node.name, null, null, true, false, false, toFiles(node.children))
                            : Objects.requireNonNull(node.file));
        }
        return files;
    }

    private static @Nullable ParsedNode add(Map<String, ParsedNode> roots, List<String> parts, boolean directory) {
        Map<String, ParsedNode> level = roots;
        for (int index = 0; index < parts.size(); index++) {
            String part = parts.get(index);
            boolean last = index == parts.size() - 1;
            ParsedNode node = level.get(part);
            if (node == null) {
                node = new ParsedNode(new ReleaseFileName(part), !last || directory);
                level.put(part, node);
                if (last) {
                    return node;
                }
            }
            if (!node.directory) {
                return null;
            }
            level = node.children;
        }
        return null;
    }

    /** The digest of the whole input and how many bytes it had, counted as they stream. */
    private static Digest md5(InputStream input) throws IOException {
        MessageDigest digest = md5();
        byte[] buffer = new byte[BUFFER_SIZE];
        long size = 0;
        int read;
        while ((read = input.read(buffer)) >= 0) {
            digest.update(buffer, 0, read);
            size += read;
        }
        return new Digest(hash(digest.digest()), size);
    }

    private record Digest(ReleaseFileHash hash, long size) {}

    private static MessageDigest md5() {
        try {
            return MessageDigest.getInstance("MD5");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("The Java runtime has no MD5 digest", e);
        }
    }

    private static ReleaseFileHash hash(byte[] digest) {
        return new ReleaseFileHash(HexFormat.of().formatHex(digest));
    }

    private static ReleaseFileId newId() {
        return new ReleaseFileId(UUID.randomUUID());
    }

    private static final class ParsedNode {

        private final ReleaseFileName name;
        private final boolean directory;
        private final Map<String, ParsedNode> children = new LinkedHashMap<>();
        private @Nullable ReleaseFile file;

        private ParsedNode(ReleaseFileName name, boolean directory) {
            this.name = name;
            this.directory = directory;
        }
    }

    private record PendingEntry(
            Entry entry, FileContent content, @Nullable ParsedNode node) {}
}
