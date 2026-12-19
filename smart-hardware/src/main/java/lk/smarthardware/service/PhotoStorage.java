package lk.smarthardware.service;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.file.*;
import java.util.UUID;
/** Saves product photos into the "uploads" folder next to the project; they are served at /uploads/... */
@Component
public class PhotoStorage {
    private final Path dir = Paths.get("uploads").toAbsolutePath();
    public PhotoStorage() throws IOException { Files.createDirectories(dir); }
    public Path getDir() { return dir; }
    private final Path slipDir = Paths.get("uploads", "slips").toAbsolutePath();
    { try { Files.createDirectories(slipDir); } catch (IOException e) { throw new IllegalStateException(e); } }
    public Path getSlipDir() { return slipDir; }
    /** Saves a customer's bank slip (image or PDF). A slip is required, so a missing file is an error. Served (login needed) at /slips/... */
    public String saveSlip(MultipartFile f) {
        if (f == null || f.isEmpty()) throw new IllegalArgumentException("Upload your bank slip (photo or PDF)");
        if (f.getSize() > 5L * 1024 * 1024) throw new IllegalArgumentException("Bank slip must be smaller than 5 MB");
        String ct = f.getContentType() == null ? "" : f.getContentType().toLowerCase();
        String ext = switch (ct) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            case "application/pdf" -> ".pdf";
            default -> null;
        };
        if (ext == null) throw new IllegalArgumentException("Bank slip must be a JPG, PNG, WEBP or PDF file");
        String name = UUID.randomUUID() + ext;
        try { f.transferTo(slipDir.resolve(name)); }
        catch (IOException e) { throw new IllegalArgumentException("Could not save the bank slip: " + e.getMessage()); }
        return "/slips/" + name;
    }
    /** Returns the public URL of the saved photo, or null when no file was chosen. */
    public String save(MultipartFile f) {
        if (f == null || f.isEmpty()) return null;
        if (f.getSize() > 5L * 1024 * 1024) throw new IllegalArgumentException("Photo must be smaller than 5 MB");
        String ct = f.getContentType() == null ? "" : f.getContentType().toLowerCase();
        String ext = switch (ct) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            case "image/gif" -> ".gif";
            default -> null;
        };
        if (ext == null) throw new IllegalArgumentException("Photo must be a JPG, PNG, WEBP or GIF image");
        String name = UUID.randomUUID() + ext;
        try { f.transferTo(dir.resolve(name)); }
        catch (IOException e) { throw new IllegalArgumentException("Could not save the photo: " + e.getMessage()); }
        return "/uploads/" + name;
    }
}
