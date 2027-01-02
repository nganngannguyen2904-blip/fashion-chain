package com.fashionchain.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.fashionchain.dto.UploadedImage;
import com.fashionchain.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Upload/xóa ảnh trên Cloudinary.
 * - Kiểm tra Content-Type, dung lượng tối đa 5MB và kiểm tra magic bytes thực tế (JPEG/PNG/GIF/WebP).
 * - Xóa ảnh cũ chỉ thực hiện sau khi transaction DB commit (afterCommit) để tránh mất ảnh nếu rollback.
 */
@Service
public class ImageService {

    private static final Logger log = LoggerFactory.getLogger(ImageService.class);
    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final long MAX_VIDEO_BYTES = 30L * 1024 * 1024;
    private static final String ROOT_FOLDER = "fashion-chain/";
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/jpg", "image/png", "image/webp", "image/gif");
    private static final Set<String> ALLOWED_VIDEO_TYPES = Set.of(
            "video/mp4", "video/webm");

    private static final String LOCAL_PREFIX = "local:";

    private final Cloudinary cloudinary;
    private final boolean configured;
    private final boolean localFallbackEnabled;
    private final Path localRoot;

    public ImageService(Cloudinary cloudinary, String cloudName) {
        this(cloudinary, cloudName, false, "uploads");
    }

    @Autowired
    public ImageService(Cloudinary cloudinary,
                        @Value("${app.cloudinary.cloud-name}") String cloudName,
                        @Value("${app.upload.local-fallback:false}") boolean localFallbackEnabled,
                        @Value("${app.upload.local-dir:uploads}") String localDir) {
        this.cloudinary = cloudinary;
        this.configured = cloudName != null && !cloudName.isBlank() && !cloudName.startsWith("YOUR_");
        this.localFallbackEnabled = localFallbackEnabled;
        this.localRoot = Paths.get(localDir).toAbsolutePath().normalize();
    }

    public boolean isConfigured() {
        return configured;
    }

    public boolean isLocalFallbackEnabled() {
        return localFallbackEnabled;
    }

    public boolean isUploadAvailable() {
        return configured || localFallbackEnabled;
    }

    /** @param folder thư mục con, ví dụ "products", "avatars", "reviews", "returns" */
    public UploadedImage upload(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Vui lòng chọn ảnh");
        }
        String type = file.getContentType();
        if (type == null || !ALLOWED_CONTENT_TYPES.contains(type.toLowerCase())) {
            throw new BusinessException("Chỉ chấp nhận file ảnh hợp lệ (JPG, PNG, WebP, GIF)");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BusinessException("Ảnh tối đa 5MB");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new BusinessException("Không thể đọc file ảnh");
        }
        if (!hasValidImageSignature(bytes)) {
            throw new BusinessException("Định dạng file ảnh không hợp lệ hoặc bị giả mạo");
        }
        if (!configured) {
            if (localFallbackEnabled) {
                return saveLocally(bytes, type, folder);
            }
            throw new BusinessException("Chưa cấu hình Cloudinary (xem application-local.yml)");
        }
        try {
            Map<?, ?> result = cloudinary.uploader().upload(bytes,
                    ObjectUtils.asMap(
                            "folder", ROOT_FOLDER + folder,
                            "resource_type", "image",
                            "quality", "auto",
                            "fetch_format", "auto"));
            return new UploadedImage((String) result.get("secure_url"), (String) result.get("public_id"));
        } catch (IOException | RuntimeException e) {
            log.error("Upload Cloudinary thất bại", e);
            throw new BusinessException("Upload ảnh thất bại, vui lòng thử lại");
        }
    }

    /** Upload video campaign (MP4/WebM tối đa 30MB) lên Cloudinary hoặc lưu cục bộ khi local-fallback bật. */
    public UploadedImage uploadVideo(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Vui lòng chọn file video");
        }
        String type = file.getContentType();
        if (type == null || !ALLOWED_VIDEO_TYPES.contains(type.toLowerCase())) {
            throw new BusinessException("Chỉ chấp nhận video định dạng MP4 hoặc WebM");
        }
        if (file.getSize() > MAX_VIDEO_BYTES) {
            throw new BusinessException("Video tối đa 30MB");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new BusinessException("Không thể đọc file video");
        }
        if (!hasValidVideoSignature(bytes)) {
            throw new BusinessException("Định dạng file video không hợp lệ (cần MP4 hoặc WebM)");
        }
        if (!configured) {
            if (localFallbackEnabled) {
                return saveLocally(bytes, type, folder);
            }
            throw new BusinessException("Chưa cấu hình Cloudinary (xem application-local.yml)");
        }
        try {
            Map<?, ?> result = cloudinary.uploader().upload(bytes,
                    ObjectUtils.asMap(
                            "folder", ROOT_FOLDER + folder,
                            "resource_type", "video"));
            return new UploadedImage((String) result.get("secure_url"), (String) result.get("public_id"));
        } catch (IOException | RuntimeException e) {
            log.error("Upload video Cloudinary thất bại", e);
            throw new BusinessException("Upload video thất bại, vui lòng thử lại");
        }
    }

    public void deleteVideo(String publicId) {
        if (publicId == null || publicId.isBlank()) {
            return;
        }
        boolean isLocal = publicId.startsWith(LOCAL_PREFIX);
        if (!isLocal && !configured) {
            return;
        }
        Runnable task = () -> {
            if (isLocal) {
                destroyNow(publicId);
                return;
            }
            try {
                cloudinary.uploader().destroy(publicId, ObjectUtils.asMap("resource_type", "video"));
            } catch (Exception e) {
                log.warn("Không xóa được video {} trên Cloudinary: {}", publicId, e.getMessage());
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    task.run();
                }
            });
        } else {
            task.run();
        }
    }

    /** Kiểm tra magic bytes video: MP4 (ftyp tại offset 4) hoặc WebM (EBML 1A 45 DF A3). */
    public static boolean hasValidVideoSignature(byte[] data) {
        if (data == null || data.length < 12) {
            return false;
        }
        if (data[4] == 'f' && data[5] == 't' && data[6] == 'y' && data[7] == 'p') {
            return true;
        }
        return (data[0] & 0xFF) == 0x1A && (data[1] & 0xFF) == 0x45
                && (data[2] & 0xFF) == 0xDF && (data[3] & 0xFF) == 0xA3;
    }

    private UploadedImage saveLocally(byte[] bytes, String contentType, String folder) {
        String safeFolder = (folder == null ? "general" : folder).replaceAll("[^a-zA-Z0-9/_-]", "")
                .replaceAll("\\.\\.", "").replaceAll("^/+|/+$", "");
        if (safeFolder.isEmpty()) {
            safeFolder = "general";
        }
        String ext = switch (contentType.toLowerCase()) {
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            case "image/gif" -> ".gif";
            case "video/mp4" -> ".mp4";
            case "video/webm" -> ".webm";
            default -> ".jpg";
        };
        String relPath = safeFolder + "/" + UUID.randomUUID().toString().replace("-", "") + ext;
        Path target = localRoot.resolve(relPath).normalize();
        if (!target.startsWith(localRoot)) {
            throw new BusinessException("Đường dẫn lưu ảnh không hợp lệ");
        }
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, bytes);
            return new UploadedImage("/uploads/" + relPath, LOCAL_PREFIX + relPath);
        } catch (IOException e) {
            log.error("Lưu ảnh cục bộ thất bại", e);
            throw new BusinessException("Không thể lưu file ảnh trên máy chủ");
        }
    }

    /**
     * Xóa ảnh cũ trên Cloudinary hoặc thư mục cục bộ. Nếu đang ở trong transaction DB,
     * trì hoãn tới afterCommit để đảm bảo rollback không làm mất ảnh đang dùng.
     */
    public void delete(String publicId) {
        if (publicId == null || publicId.isBlank()) {
            return;
        }
        boolean isLocal = publicId.startsWith(LOCAL_PREFIX);
        if (!isLocal && !configured) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    destroyNow(publicId);
                }
            });
        } else {
            destroyNow(publicId);
        }
    }

    private void destroyNow(String publicId) {
        if (publicId.startsWith(LOCAL_PREFIX)) {
            String rel = publicId.substring(LOCAL_PREFIX.length());
            Path target = localRoot.resolve(rel).normalize();
            if (target.startsWith(localRoot)) {
                try {
                    Files.deleteIfExists(target);
                } catch (IOException e) {
                    log.warn("Không xóa được ảnh cục bộ {}: {}", publicId, e.getMessage());
                }
            }
            return;
        }
        try {
            cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
        } catch (Exception e) {
            log.warn("Không xóa được ảnh {} trên Cloudinary: {}", publicId, e.getMessage());
        }
    }

    /** Kiểm tra magic bytes thực tế: JPEG (FF D8 FF), PNG (89 50 4E 47), GIF (47 49 46 38), WebP (RIFF..WEBP). */
    public static boolean hasValidImageSignature(byte[] data) {
        if (data == null || data.length < 4) {
            return false;
        }
        // JPEG
        if ((data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8 && (data[2] & 0xFF) == 0xFF) {
            return true;
        }
        // PNG
        if ((data[0] & 0xFF) == 0x89 && data[1] == 'P' && data[2] == 'N' && data[3] == 'G') {
            return true;
        }
        // GIF
        if (data[0] == 'G' && data[1] == 'I' && data[2] == 'F' && data[3] == '8') {
            return true;
        }
        // WebP: RIFF....WEBP
        if (data.length >= 12 && data[0] == 'R' && data[1] == 'I' && data[2] == 'F' && data[3] == 'F'
                && data[8] == 'W' && data[9] == 'E' && data[10] == 'B' && data[11] == 'P') {
            return true;
        }
        return false;
    }
}
