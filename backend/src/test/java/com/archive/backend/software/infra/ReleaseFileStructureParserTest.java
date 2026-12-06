package com.archive.backend.software.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.archive.backend.hardware.domain.PlatformCode;
import com.archive.backend.software.domain.ReleaseArchiveUpload;
import com.archive.backend.software.domain.ReleaseFile;
import com.archive.backend.software.domain.ReleaseFileHash;
import com.archive.backend.software.domain.ReleaseFileStructureParser;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ReleaseFileStructureParserTest {

    private static final PlatformCode VECTOR = new PlatformCode("vector");
    private static final long EXPANDED_BYTES = 8192;
    private static final int CONTAINER_DEPTH = 3;
    private static final byte[] NOTES = "release notes\n".repeat(48).getBytes(StandardCharsets.UTF_8);
    private static final byte[] ROM = "vector program\n".repeat(48).getBytes(StandardCharsets.UTF_8);

    @ParameterizedTest
    @CsvSource({
        "release-rar4.rar, docs, ИГРА.ROM",
        "release-rar5.rar, docs, ИГРА.ROM",
        "release-solid.7z, empty, ABOUT.txt"
    })
    void showsSolidArchivesBySignatureWithOrderedFoldersAndHashedFiles(
            String fixture, String firstDirectory, String firstFile) throws Exception {
        byte[] archive = fixture(fixture);

        ReleaseFile root = parse("bundle.data", archive, EXPANDED_BYTES, CONTAINER_DEPTH);

        assertThat(root.unreadable()).isFalse();
        assertThat(root.md5()).isEqualTo(md5(archive));
        assertThat(root.children())
                .extracting(child -> child.name().value())
                .containsExactlyInAnyOrder("docs", "empty")
                .startsWith(firstDirectory);
        ReleaseFile empty = childNamed(root, "empty");
        assertThat(empty.directory()).isTrue();
        assertThat(empty.children()).isEmpty();
        assertThat(empty.md5()).isNull();
        ReleaseFile docs = childNamed(root, "docs");
        assertThat(docs.directory()).isTrue();
        assertThat(docs.children())
                .extracting(child -> child.name().value())
                .containsExactlyInAnyOrder("ABOUT.txt", "ИГРА.ROM")
                .startsWith(firstFile);
        ReleaseFile notes = childNamed(docs, "ABOUT.txt");
        assertThat(notes.md5()).isEqualTo(md5(NOTES));
        assertThat(notes.executable()).isFalse();
        ReleaseFile rom = childNamed(docs, "ИГРА.ROM");
        assertThat(rom.md5()).isEqualTo(md5(ROM));
        assertThat(rom.executable()).isTrue();
    }

    @Test
    void opensMixedArchiveFormatsInsideZipAndLeavesAnExecutableIntact() throws Exception {
        byte[] sevenZ = fixture("nested.7z");
        byte[] rar = fixture("release-rar5.rar");
        byte[] zip = zip(Map.of("inner.data", sevenZ, "standalone.ROM", rar));

        ReleaseFile root = parse("bundle.zip", zip, EXPANDED_BYTES, CONTAINER_DEPTH);

        ReleaseFile inner = childNamed(root, "inner.data");
        assertThat(inner.md5()).isEqualTo(md5(sevenZ));
        assertThat(inner.children()).hasSize(1);
        ReleaseFile parts = childNamed(inner, "parts.data");
        assertThat(parts.md5()).isEqualTo(md5(rar));
        assertThat(childNamed(childNamed(parts, "docs"), "ABOUT.txt").md5()).isEqualTo(md5(NOTES));
        ReleaseFile standalone = childNamed(root, "standalone.ROM");
        assertThat(standalone.md5()).isEqualTo(md5(rar));
        assertThat(standalone.executable()).isTrue();
        assertThat(standalone.children()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"IBM866", "UTF-8"})
    void readsZipNamesWrittenByDosArchiversAndInUnicode(String charset) throws Exception {
        byte[] zip = zip(Map.of("КОРИДОР.bin", ROM), Charset.forName(charset));

        ReleaseFile root = parse("vostochnij_koridor.zip", zip, EXPANDED_BYTES, CONTAINER_DEPTH);

        assertThat(root.unreadable()).isFalse();
        assertThat(childNamed(root, "КОРИДОР.bin").md5()).isEqualTo(md5(ROM));
    }

    @ParameterizedTest
    @ValueSource(strings = {"release-rar4.rar", "release-rar5.rar", "release-solid.7z"})
    void hidesTheWholeTreeWhenANestedArchiveIsTruncated(String fixture) throws Exception {
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("about.txt", NOTES);
        files.put("truncated.data", Arrays.copyOf(fixture(fixture), 10));
        byte[] zip = zip(files);

        assertUnreadable(parse("bundle.zip", zip, EXPANDED_BYTES, CONTAINER_DEPTH), zip);
    }

    @ParameterizedTest
    @ValueSource(strings = {"encrypted.rar", "encrypted.7z"})
    void hidesContentsWhenAnEntryRequiresAPassword(String fixture) throws Exception {
        byte[] archive = fixture(fixture);

        assertUnreadable(parse("protected.data", archive, EXPANDED_BYTES, CONTAINER_DEPTH), archive);
    }

    @Test
    void hidesContentsWhenAnEntryIsCorruptDespiteValidHeaders() throws Exception {
        byte[] archive = fixture("release-solid.7z");
        // The solid LZMA2 block starts at byte 32. Its control byte cannot be 0x03.
        archive[32] = 0x03;

        assertUnreadable(parse("damaged.data", archive, EXPANDED_BYTES, CONTAINER_DEPTH), archive);
    }

    @ParameterizedTest
    @ValueSource(strings = {"release-rar4.rar", "release-rar5.rar", "release-solid.7z"})
    void appliesOneExpandedSizeLimitAcrossDifferentArchiveFormats(String fixture) throws Exception {
        byte[] inner = fixture(fixture);
        byte[] zip = zip(Map.of("inner.data", inner));
        long expanded = (long) inner.length + NOTES.length + ROM.length;

        assertUnreadable(parse("bundle.zip", zip, expanded - 1, CONTAINER_DEPTH), zip);
        ReleaseFile atLimit = parse("bundle.zip", zip, expanded, CONTAINER_DEPTH);
        assertThat(atLimit.unreadable()).isFalse();
        assertThat(childNamed(childNamed(atLimit, "inner.data"), "docs").children())
                .hasSize(2);
    }

    @Test
    void appliesOneDepthLimitAcrossDifferentArchiveFormats() throws Exception {
        byte[] zip = zip(Map.of("inner.data", fixture("nested.7z")));

        assertUnreadable(parse("bundle.zip", zip, EXPANDED_BYTES, CONTAINER_DEPTH - 1), zip);
    }

    private static ReleaseFile parse(String name, byte[] bytes, long maxExpandedBytes, int maxDepth) {
        ReleaseFileStructureParser parser = new ReleaseFileTreeParser(
                new ReleaseFileParserProperties(maxExpandedBytes, maxDepth),
                List.of(
                        new ZipReleaseArchiveReader(),
                        new RarReleaseArchiveReader(),
                        new SevenZReleaseArchiveReader()));
        return parser.parse(
                VECTOR, new ReleaseArchiveUpload(name, bytes.length, () -> new ByteArrayInputStream(bytes)));
    }

    private static ReleaseFile childNamed(ReleaseFile parent, String name) {
        assertThat(parent.children()).extracting(child -> child.name().value()).contains(name);
        return parent.children().stream()
                .filter(child -> child.name().value().equals(name))
                .findFirst()
                .orElseThrow();
    }

    private static void assertUnreadable(ReleaseFile root, byte[] archive) throws NoSuchAlgorithmException {
        assertThat(root.unreadable()).isTrue();
        assertThat(root.children()).isEmpty();
        assertThat(root.md5()).isEqualTo(md5(archive));
    }

    private static byte[] fixture(String name) throws IOException {
        try (InputStream input = Objects.requireNonNull(
                ReleaseFileStructureParserTest.class.getResourceAsStream("/release-files/" + name))) {
            return input.readAllBytes();
        }
    }

    private static byte[] zip(Map<String, byte[]> files) throws IOException {
        return zip(files, StandardCharsets.UTF_8);
    }

    private static byte[] zip(Map<String, byte[]> files, Charset names) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes, names)) {
            for (Map.Entry<String, byte[]> file : files.entrySet()) {
                ZipEntry entry = new ZipEntry(file.getKey());
                entry.setTime(0);
                zip.putNextEntry(entry);
                zip.write(file.getValue());
                zip.closeEntry();
            }
        }
        return bytes.toByteArray();
    }

    private static ReleaseFileHash md5(byte[] bytes) throws NoSuchAlgorithmException {
        return new ReleaseFileHash(
                HexFormat.of().formatHex(MessageDigest.getInstance("MD5").digest(bytes)));
    }
}
