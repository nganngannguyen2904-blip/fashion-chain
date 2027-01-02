package com.fashionchain.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import com.fashionchain.dto.UploadedImage;
import com.fashionchain.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.*;

class ImageServiceTest {

    Cloudinary cloudinary = mock(Cloudinary.class);
    Uploader uploader = mock(Uploader.class);
    ImageService images = new ImageService(cloudinary, "demo-cloud");

    @BeforeEach
    void setUp() {
        when(cloudinary.uploader()).thenReturn(uploader);
    }

    private static MockMultipartFile validJpeg(int size) {
        byte[] bytes = new byte[Math.max(size, 4)];
        bytes[0] = (byte) 0xFF;
        bytes[1] = (byte) 0xD8;
        bytes[2] = (byte) 0xFF;
        bytes[3] = (byte) 0xE0;
        return new MockMultipartFile("image", "a.jpg", "image/jpeg", bytes);
    }

    private static MockMultipartFile validPng(int size) {
        byte[] bytes = new byte[Math.max(size, 8)];
        bytes[0] = (byte) 0x89;
        bytes[1] = 'P';
        bytes[2] = 'N';
        bytes[3] = 'G';
        return new MockMultipartFile("image", "a.png", "image/png", bytes);
    }

    @Test
    void upload_ok_returnsSecureUrlAndPublicId() throws Exception {
        when(uploader.upload(any(), anyMap())).thenReturn(Map.of(
                "secure_url", "https://res.cloudinary.com/demo-cloud/image/upload/x.jpg",
                "public_id", "fashion-chain/products/x"));
        UploadedImage img = images.upload(validJpeg(1000), "products");
        assertThat(img).isEqualTo(new UploadedImage("https://res.cloudinary.com/demo-cloud/image/upload/x.jpg",
                "fashion-chain/products/x"));
        verify(uploader).upload(any(), argThat(m -> "fashion-chain/products".equals(m.get("folder"))));
    }

    @Test
    void upload_nonImage_rejected() throws Exception {
        MockMultipartFile pdf = new MockMultipartFile("image", "x.pdf", "application/pdf", "%PDF-1.4".getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> images.upload(pdf, "products"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("ảnh");
        verify(uploader, never()).upload(any(), anyMap());
    }

    @Test
    void upload_spoofedMagicBytes_rejected() throws Exception {
        MockMultipartFile spoofed = new MockMultipartFile("image", "evil.jpg", "image/jpeg",
                "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> images.upload(spoofed, "products"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("không hợp lệ");
        verify(uploader, never()).upload(any(), anyMap());
    }

    @Test
    void upload_over5MB_rejected() throws Exception {
        assertThatThrownBy(() -> images.upload(validPng(5 * 1024 * 1024 + 1), "products"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("5MB");
        verify(uploader, never()).upload(any(), anyMap());
    }

    @Test
    void upload_emptyFile_rejected() throws Exception {
        MockMultipartFile empty = new MockMultipartFile("image", "a.png", "image/png", new byte[0]);
        assertThatThrownBy(() -> images.upload(empty, "products"))
                .isInstanceOf(BusinessException.class);
        verify(uploader, never()).upload(any(), anyMap());
    }

    @Test
    void upload_notConfigured_rejected() {
        ImageService unconfigured = new ImageService(cloudinary, "YOUR_CLOUD_NAME");
        assertThatThrownBy(() -> unconfigured.upload(validPng(100), "products"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Cloudinary");
    }

    @Test
    void delete_failureIsSwallowed() throws Exception {
        when(uploader.destroy(any(), anyMap())).thenThrow(new RuntimeException("network"));
        images.delete("fashion-chain/products/x");
        images.delete(null);
        verify(uploader, times(1)).destroy(any(), anyMap());
    }

    @Test
    void localFallback_savesAndDeletesValidatedImageWhenCloudinaryNotConfigured(@org.junit.jupiter.api.io.TempDir java.nio.file.Path tempDir) {
        ImageService localSvc = new ImageService(cloudinary, "YOUR_CLOUD_NAME", true, tempDir.toString());
        UploadedImage saved = localSvc.upload(validPng(256), "products/ao-raglan/do");
        assertThat(saved.url()).startsWith("/uploads/products/ao-raglan/do/").endsWith(".png");
        assertThat(saved.publicId()).startsWith("local:products/ao-raglan/do/");

        java.nio.file.Path diskFile = tempDir.resolve(saved.publicId().substring("local:".length()));
        assertThat(java.nio.file.Files.exists(diskFile)).isTrue();

        localSvc.delete(saved.publicId());
        assertThat(java.nio.file.Files.exists(diskFile)).isFalse();
    }
}
