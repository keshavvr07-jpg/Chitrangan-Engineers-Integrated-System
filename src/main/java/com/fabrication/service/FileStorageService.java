package com.fabrication.service;

import com.fabrication.exception.BadRequestException;
import com.fabrication.exception.NotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

/**
 * Safe uploads: the file type is decided from the file's first bytes (not from the name or the browser's
 * Content-Type), size is capped, and files are saved under random names outside the web-served folders.
 */
@Service
public class FileStorageService {
    public static final String GALLERY = "gallery";
    public static final String ATTACHMENTS = "attachments";
    public static final String AVATARS = "avatars";
    public static final String MEDIA = "media";
    private static final long MAX_BYTES = 5L * 1024 * 1024;

    public record StoredFile(String storedName, String originalName, String contentType, long size) {}

    private final Path root;

    public FileStorageService(@Value("${app.upload-dir:uploads}") String dir) {
        this.root = Paths.get(dir).toAbsolutePath().normalize();
    }

    public Path root() { return root; }

    public Path dir(String sub) {
        Path p = root.resolve(sub).normalize();
        try { Files.createDirectories(p); } catch (IOException e) { throw new UncheckedIOException(e); }
        return p;
    }

    public StoredFile storeImage(MultipartFile file, String sub) { return store(file, sub, false); }

    public StoredFile storeAvatar(MultipartFile file) { return store(file, AVATARS, false); }

    public StoredFile storeMedia(MultipartFile file) { return store(file, MEDIA, false); }

    public StoredFile storeAttachment(MultipartFile file) { return store(file, ATTACHMENTS, true); }

    private StoredFile store(MultipartFile file, String sub, boolean allowPdf) {
        if (file == null || file.isEmpty()) throw new BadRequestException("The selected file is empty.");
        if (file.getSize() > MAX_BYTES) throw new BadRequestException("Each file must be 5 MB or smaller.");
        String[] type = sniff(file, allowPdf);
        String original = cleanName(file.getOriginalFilename());
        String stored = UUID.randomUUID().toString().replace("-", "") + type[0];
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, dir(sub).resolve(stored));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return new StoredFile(stored, original, type[1], file.getSize());
    }

    /** Returns {extension, contentType} or rejects the file. */
    private String[] sniff(MultipartFile file, boolean allowPdf) {
        byte[] h = new byte[12];
        int n;
        try (InputStream in = file.getInputStream()) { n = in.readNBytes(h, 0, h.length); }
        catch (IOException e) { throw new UncheckedIOException(e); }
        if (n >= 3 && (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF) return new String[]{".jpg", "image/jpeg"};
        if (n >= 8 && (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G' && h[4] == 0x0D && h[5] == 0x0A && h[6] == 0x1A && h[7] == 0x0A)
            return new String[]{".png", "image/png"};
        if (n >= 12 && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F' && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P')
            return new String[]{".webp", "image/webp"};
        if (allowPdf && n >= 4 && h[0] == '%' && h[1] == 'P' && h[2] == 'D' && h[3] == 'F') return new String[]{".pdf", "application/pdf"};
        throw new BadRequestException(allowPdf ? "Only JPG, PNG, WEBP or PDF files are allowed." : "Only JPG, PNG or WEBP images are allowed.");
    }

    private static String cleanName(String name) {
        String n = name == null ? "file" : name.replace('\\', '/');
        n = n.substring(n.lastIndexOf('/') + 1).replaceAll("[^A-Za-z0-9._ -]", "_");
        if (n.isBlank()) n = "file";
        return n.length() > 200 ? n.substring(n.length() - 200) : n;
    }

    public Resource load(String sub, String storedName) {
        Path base = dir(sub);
        Path p = base.resolve(storedName).normalize();
        if (!p.startsWith(base) || !Files.isRegularFile(p)) throw new NotFoundException("File not found.");
        return new FileSystemResource(p);
    }

    public Resource loadOptional(String sub, String storedName) {
        if (storedName == null || storedName.isBlank()) return null;
        Path base = dir(sub);
        Path p = base.resolve(storedName).normalize();
        if (!p.startsWith(base) || !Files.isRegularFile(p)) return null;
        return new FileSystemResource(p);
    }

    public String contentTypeFor(String storedName) {
        if (storedName == null) return "application/octet-stream";
        String lower = storedName.toLowerCase();
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".webp")) return "image/webp";
        if (lower.endsWith(".pdf")) return "application/pdf";
        return "application/octet-stream";
    }

    public void delete(String sub, String storedName) {
        if (storedName == null) return;
        try {
            Path base = dir(sub);
            Path p = base.resolve(storedName).normalize();
            if (p.startsWith(base)) Files.deleteIfExists(p);
        } catch (IOException ignored) { /* a leftover file is harmless */ }
    }
}
