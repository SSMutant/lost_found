package app.service;

import app.model.Item;
import app.persistence.ItemRepository;
import app.storage.FileStorage;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public class LostFoundService {
    private final ItemRepository repo = new ItemRepository();

    public Item addItem(Item item, Path selectedImage) throws Exception {
        // Backwards-compatible method delegates with no creator
        return addItem(item, selectedImage, null);
    }

    public Item addItem(Item item, Path selectedImage, String createdBy) throws Exception {
        if (item.getName() == null || item.getName().isBlank())
            throw new IllegalArgumentException("Name is required");
        if (item.getStatus() == null || item.getStatus().isBlank())
            item.setStatus("LOST");

        String now = Instant.now().toString();
        item.setCreatedAt(now);
        item.setUpdatedAt(now);
        if (createdBy != null && !createdBy.isBlank()) {
            item.setCreatedBy(createdBy);
        }

        if (selectedImage != null) {
            String relative = FileStorage.saveImage(selectedImage);
            item.setImagePath(relative);
        }
        return repo.saveNew(item);
    }

    public void markClaimed(int itemId) {
        Optional<Item> opt = repo.findById(itemId);
        if (opt.isEmpty()) return;
        Item it = opt.get();
        it.setStatus("CLAIMED");
        it.setUpdatedAt(Instant.now().toString());
        repo.save(it);
    }

    public List<Item> listAll() { return repo.findAll(); }

    public List<Item> search(String query, String status) { return repo.search(query, status); }
}
