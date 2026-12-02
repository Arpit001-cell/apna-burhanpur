package com.apnaburhanpur.service;

import com.apnaburhanpur.exception.ApiException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileStorageService {

    private static final long MAX_BYTES = 3L * 1024 * 1024;
    private final Path root;

    public FileStorageService(@Value("${app.upload-dir:./data/uploads}") String dir) throws IOException {
        this.root = Path.of(dir).toAbsolutePath().normalize();
        Files.createDirectories(root);
    }

    public Path getRoot() {
        return root;
    }

    /** Photo save karke uska URL (/uploads/abc.jpg) deta hai. */
    public String saveImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw bad("Photo chuno");
        }
        if (file.getSize() > MAX_BYTES) {
            throw bad("Photo 3 MB se chhoti honi chahiye");
        }

        byte[] head;
        try (InputStream in = file.getInputStream()) {
            head = in.readNBytes(12);
        } catch (IOException e) {
            throw bad("Photo padh nahi paye");
        }
        String ext = detectExtension(head);
        if (ext == null) {
            throw bad("Sirf JPG, PNG ya WEBP photo chalegi");
        }

        String name = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, root.resolve(name));
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Photo save nahi ho payi");
        }
        return "/uploads/" + name;
    }

    public void delete(String url) {
        if (url == null || !url.startsWith("/uploads/")) {
            return;
        }
        try {
            Files.deleteIfExists(root.resolve(Path.of(url).getFileName().toString()));
        } catch (IOException ignored) {
            // file na hate to bhi chalega
        }
    }

    private static String detectExtension(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (b.length >= 4 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') {
            return "png";
        }
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return "webp";
        }
        return null;
    }

    private ApiException bad(String msg) {
        return new ApiException(HttpStatus.BAD_REQUEST, msg);
    }
}