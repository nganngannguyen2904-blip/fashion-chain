package com.fashionchain.dto;

/** publicId dùng để xóa ảnh trên Cloudinary khi thay ảnh mới. */
public record UploadedImage(String url, String publicId) {
}
