package app.storage;

import java.io.IOException;
import java.nio.file.*;
import java.util.UUID;

public class FileStorage {
    public static final Path DATA_DIR = Paths.get("data");
    public static final Path IMAGES_DIR = DATA_DIR.resolve("images");

    static {
        try {
            if (!Files.exists(DATA_DIR)) Files.createDirectories(DATA_DIR);
            if (!Files.exists(IMAGES_DIR)) Files.createDirectories(IMAGES_DIR);
        } catch (IOException e) {
            throw new RuntimeException("Failed to initialize storage directories", e);
        }
    }

    // Returns relative path like "images/abc123.jpg"
    public static String saveImage(Path source) throws IOException {
        if (source == null || !Files.exists(source)) return null;
        String ext = getExtension(source.getFileName().toString());
        String filename = UUID.randomUUID().toString().replace("-", "");
        if (!ext.isBlank()) filename += "." + ext;
        Path dest = IMAGES_DIR.resolve(filename);
        Files.copy(source, dest, StandardCopyOption.REPLACE_EXISTING);
        return "images/" + filename;
    }

    public static Path resolveRelative(String relative) {
        if (relative == null || relative.isBlank()) return null;
        return DATA_DIR.resolve(relative.replace("/", System.getProperty("file.separator")));
    }

    private static String getExtension(String name) {
        int idx = name.lastIndexOf('.');
        return (idx >= 0 && idx < name.length() - 1) ? name.substring(idx + 1) : "";
    }
}
