package app.persistence;

import app.model.Item;
import app.storage.FileStorage;
import app.util.IdGenerator;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;

public class ItemRepository {
    private static final Path ITEMS_DIR = FileStorage.DATA_DIR.resolve("items");

    static {
        try {
            if (!Files.exists(ITEMS_DIR)) Files.createDirectories(ITEMS_DIR);
        } catch (IOException e) {
            throw new RuntimeException("Failed to create items directory", e);
        }
    }

    public Item saveNew(Item item) {
        if (item.getId() != null) throw new IllegalArgumentException("Item already has an ID");
        int id = IdGenerator.nextId();
        item.setId(id);
        write(item);
        return item;
    }

    public void save(Item item) {
        if (item.getId() == null) throw new IllegalArgumentException("Item has no ID");
        write(item);
    }

    public Optional<Item> findById(int id) {
        Path f = fileFor(id);
        if (!Files.exists(f)) return Optional.empty();
        try (InputStream in = Files.newInputStream(f)) {
            Properties p = new Properties();
            p.load(in);
            return Optional.of(fromProperties(p));
        } catch (IOException e) {
            throw new RuntimeException("Failed to read item " + id, e);
        }
    }

    public List<Item> findAll() {
        try {
            List<Item> out = new ArrayList<>();
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(ITEMS_DIR, "*.properties")) {
                for (Path p : stream) {
                    try (InputStream in = Files.newInputStream(p)) {
                        Properties pr = new Properties();
                        pr.load(in);
                        out.add(fromProperties(pr));
                    }
                }
            }
            out.sort(Comparator.comparing(Item::getUpdatedAt, Comparator.nullsLast(Comparator.naturalOrder())).reversed());
            return out;
        } catch (IOException e) {
            throw new RuntimeException("Failed to list items", e);
        }
    }

    public List<Item> search(String query, String status) {
        String q = query == null ? "" : query.toLowerCase(Locale.ROOT).trim();
        String st = status == null ? "ALL" : status.trim().toUpperCase(Locale.ROOT);
        List<Item> all = findAll();
        List<Item> res = new ArrayList<>();
        for (Item it : all) {
            if (!"ALL".equals(st) && it.getStatus() != null && !st.equals(it.getStatus())) continue;
            if (q.isBlank()) { res.add(it); continue; }
            if (matches(it, q)) res.add(it);
        }
        return res;
    }

    private boolean matches(Item it, String q) {
        return contains(it.getName(), q) || contains(it.getDescription(), q) || contains(it.getLocation(), q)
                || contains(it.getCategory(), q) || contains(it.getReporterName(), q) || contains(it.getContact(), q);
    }

    private boolean contains(String s, String q) {
        return s != null && s.toLowerCase(Locale.ROOT).contains(q);
    }

    private void write(Item item) {
        Path f = fileFor(item.getId());
        Properties p = new Properties();
        p.setProperty("id", String.valueOf(item.getId()));
        if (item.getName() != null) p.setProperty("name", item.getName());
        if (item.getDescription() != null) p.setProperty("description", item.getDescription());
        if (item.getCategory() != null) p.setProperty("category", item.getCategory());
        if (item.getStatus() != null) p.setProperty("status", item.getStatus());
        if (item.getLocation() != null) p.setProperty("location", item.getLocation());
        if (item.getDate() != null) p.setProperty("date", item.getDate());
        if (item.getReporterName() != null) p.setProperty("reporterName", item.getReporterName());
        if (item.getContact() != null) p.setProperty("contact", item.getContact());
        if (item.getImagePath() != null) p.setProperty("imagePath", item.getImagePath());
        if (item.getCreatedBy() != null) p.setProperty("createdBy", item.getCreatedBy());
        if (item.getCreatedAt() != null) p.setProperty("createdAt", item.getCreatedAt());
        if (item.getUpdatedAt() != null) p.setProperty("updatedAt", item.getUpdatedAt());
        try (OutputStream out = Files.newOutputStream(f, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            p.store(out, "Item " + item.getId());
        } catch (IOException e) {
            throw new RuntimeException("Failed to write item " + item.getId(), e);
        }
    }

    private Item fromProperties(Properties p) {
        Item it = new Item();
        String id = p.getProperty("id");
        if (id != null && !id.isBlank()) it.setId(Integer.parseInt(id));
        it.setName(p.getProperty("name"));
        it.setDescription(p.getProperty("description"));
        it.setCategory(p.getProperty("category"));
        it.setStatus(p.getProperty("status"));
        it.setLocation(p.getProperty("location"));
        it.setDate(p.getProperty("date"));
        it.setReporterName(p.getProperty("reporterName"));
        it.setContact(p.getProperty("contact"));
        it.setImagePath(p.getProperty("imagePath"));
        it.setCreatedBy(p.getProperty("createdBy"));
        it.setCreatedAt(p.getProperty("createdAt"));
        it.setUpdatedAt(p.getProperty("updatedAt"));
        return it;
    }

    private Path fileFor(int id) {
        return ITEMS_DIR.resolve(id + ".properties");
    }

    public boolean delete(int id) {
        Path f = fileFor(id);
        try {
            return Files.deleteIfExists(f);
        } catch (IOException e) {
            throw new RuntimeException("Failed to delete item " + id, e);
        }
    }
}
