package app.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

public class IdGenerator {
    private static final Path DATA_DIR = Paths.get("data");
    private static final Path SEQ_FILE = DATA_DIR.resolve("sequence.txt");

    public static synchronized int nextId() {
        try {
            if (!Files.exists(DATA_DIR)) Files.createDirectories(DATA_DIR);
            int current = 0;
            if (Files.exists(SEQ_FILE)) {
                String s = Files.readString(SEQ_FILE, StandardCharsets.UTF_8).trim();
                if (!s.isBlank()) current = Integer.parseInt(s);
            }
            int next = current + 1;
            Files.writeString(SEQ_FILE, Integer.toString(next), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            return next;
        } catch (IOException e) {
            throw new RuntimeException("Failed to allocate new ID", e);
        }
    }
}
