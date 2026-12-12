package vn.iotstar.services;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.Locale;
import java.util.UUID;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

@Component
@Slf4j
public class ImageStorage {

    private final Path directory;

    public ImageStorage(@Value("${app.upload-directory}") String directory) {
        this.directory = Path.of(directory).toAbsolutePath().normalize();
    }

    public String save(MultipartFile file) {
        try {
            String filename = UUID.randomUUID() + extensionOf(file);
            Files.createDirectories(directory);
            Path target = directory.resolve(filename);

            // Nếu DB rollback, dọn file vừa ghi cùng thao tác đó.
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status == STATUS_ROLLED_BACK) {
                        deleteQuietly(target);
                    }
                }
            });

            try (InputStream input = file.getInputStream()) {
                Files.copy(input, target);
            }
            return filename;
        } catch (IOException ex) {
            log.warn("Không thể lưu ảnh tải lên", ex);
            throw new ServiceImageException("Không thể lưu ảnh. Hãy thử tải lại.", ex);
        }
    }

    public void deleteAfterCommit(String filename) {
        if (filename == null || filename.isBlank()) {
            return;
        }
        Path target = directory.resolve(filename).normalize();
        if (!directory.equals(target.getParent())) {
            return;
        }

        // Giữ ảnh cũ cho đến khi dữ liệu thay đổi đã được lưu thành công.
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                deleteQuietly(target);
            }
        });
    }

    private String extensionOf(MultipartFile file) throws IOException {
        try (InputStream input = file.getInputStream();
             ImageInputStream image = ImageIO.createImageInputStream(input)) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(image);
            if (!readers.hasNext()) {
                throw invalidImage();
            }
            ImageReader reader = readers.next();
            try {
                String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                String extension = switch (format) {
                    case "jpeg" -> ".jpg";
                    case "png" -> ".png";
                    case "gif" -> ".gif";
                    default -> throw invalidImage();
                };
                reader.setInput(image, true, true);
                reader.getWidth(0);
                reader.getHeight(0);
                return extension;
            } catch (IOException ex) {
                throw new ServiceImageException("Không thể đọc ảnh. Hãy chọn ảnh JPG, PNG hoặc GIF hợp lệ.", ex);
            } finally {
                reader.dispose();
            }
        }
    }

    private ServiceImageException invalidImage() {
        return new ServiceImageException("Hãy chọn ảnh JPG, PNG hoặc GIF hợp lệ.");
    }

    private void deleteQuietly(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException ex) {
            log.warn("Không thể xóa ảnh {}", file.getFileName(), ex);
        }
    }
}
