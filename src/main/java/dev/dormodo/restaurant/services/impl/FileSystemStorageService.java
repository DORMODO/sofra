package dev.dormodo.restaurant.services.impl;

import dev.dormodo.restaurant.exceptions.StorageException;
import dev.dormodo.restaurant.services.StorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
public class FileSystemStorageService implements StorageService {
    private static final Pattern ID = Pattern.compile("[a-f0-9-]{36}");
    private final Path root;

    public FileSystemStorageService(@Value("${app.storage.location:uploads}") String location) throws IOException {
        root = Files.createDirectories(Path.of(location)).toRealPath();
    }

    @Override
    public String store(MultipartFile file, String filename) {
        if (!ID.matcher(filename).matches() || file.isEmpty() || file.getSize() > 5 * 1024 * 1024) {
            throw new IllegalArgumentException("Expected a non-empty image up to 5 MiB");
        }
        try (var input = file.getInputStream();
             var stream = ImageIO.createImageInputStream(input)) {
            var readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw new IllegalArgumentException("Expected JPEG or PNG");
            var reader = readers.next();
            try {
                String ext = switch (reader.getFormatName().toLowerCase(java.util.Locale.ROOT)) {
                    case "jpeg", "jpg" -> ".jpg";
                    case "png" -> ".png";
                    default -> throw new IllegalArgumentException("Expected JPEG or PNG");
                };
                reader.setInput(stream);
                if ((long) reader.getWidth(0) * reader.getHeight(0) > 16_000_000L)
                    throw new IllegalArgumentException("Image too large");
                reader.read(0);
                filename += ext;
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("Unreadable image", e);
        }
        try (var input = file.getInputStream()) {
            Files.copy(input, root.resolve(filename));
            return filename;
        } catch (IOException e) {
            throw new StorageException("Failed to save image", e);
        }
    }

    @Override
    public Optional<Resource> loadAsResource(String filename) {
        if (!filename.matches("[a-f0-9-]{36}\\.(jpg|png)")) return Optional.empty();
        var path = root.resolve(filename);
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) || !Files.isReadable(path))
            return Optional.empty();
        return Optional.of(new PathResource(path));
    }
}
