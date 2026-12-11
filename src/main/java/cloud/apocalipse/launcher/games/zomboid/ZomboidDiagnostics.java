package cloud.apocalipse.launcher.games.zomboid;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Optional;

public final class ZomboidDiagnostics {
    private static final int LOG_TAIL_BYTES = 128 * 1024;
    private static final int MAX_SUMMARY_BYTES = 4096;
    private static final Gson GSON = new Gson();

    private ZomboidDiagnostics() {}

    public static String logTail(Path path) throws IOException {
        try (var file = FileChannel.open(path, StandardOpenOption.READ)) {
            long size = file.size();
            long offset = Math.max(0, size - LOG_TAIL_BYTES);
            var buffer = ByteBuffer.allocate((int) (size - offset));
            file.position(offset);
            while (buffer.hasRemaining() && file.read(buffer) > 0) {
                // Read only the available tail if the file was truncated concurrently.
            }
            byte[] bytes = buffer.array();
            int start = 0;
            if (offset > 0) {
                while (start < buffer.position() && bytes[start] != '\n') start++;
                if (start + 1 < buffer.position()) {
                    start++;
                } else {
                    // A single oversized line still has a useful tail. Skip any split UTF-8 sequence.
                    start = 0;
                    while (start < buffer.position() && (bytes[start] & 0xc0) == 0x80) start++;
                }
            }
            return new String(bytes, start, buffer.position() - start, StandardCharsets.UTF_8);
        }
    }

    public static Optional<FrameSummary> frameSummary(Path path) throws IOException {
        try (var input = Files.newInputStream(path)) {
            byte[] bytes = input.readNBytes(MAX_SUMMARY_BYTES + 1);
            if (bytes.length > MAX_SUMMARY_BYTES) throw new IOException("Frame summary exceeds its size limit");
            var summary = GSON.fromJson(new String(bytes, StandardCharsets.UTF_8), FrameSummary.class);
            if (summary == null || summary.schemaVersion() != 1 || summary.frames() < 0
                    || summary.slowFrames() < 0 || summary.slowFrames() > summary.frames()
                    || summary.maxNanos() < 0 || summary.totalNanos() < summary.maxNanos()
                    || summary.cadenceSamples() < 0 || summary.cadenceSamples() > summary.frames()
                    || summary.cadenceNanos() < summary.cadenceSamples()) {
                throw new IOException("Invalid client frame summary");
            }
            return summary.frames() == 0 ? Optional.empty() : Optional.of(summary);
        } catch (JsonParseException malformed) {
            throw new IOException("Invalid client frame summary", malformed);
        }
    }

    public record FrameSummary(int schemaVersion, long frames, long totalNanos, long maxNanos, long slowFrames,
                               long cadenceNanos, long cadenceSamples) {
        public double meanFrameMillis() { return totalNanos / (frames * 1_000_000.0); }

        public double maxFrameMillis() { return maxNanos / 1_000_000.0; }

        public double averageFrameStepRate() { return cadenceSamples * 1_000_000_000.0 / cadenceNanos; }
    }
}
