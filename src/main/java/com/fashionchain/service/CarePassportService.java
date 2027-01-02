package com.fashionchain.service;

import com.fashionchain.entity.Product;
import com.fashionchain.entity.ProductCareGuide;
import com.fashionchain.repository.ProductCareGuideRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class CarePassportService {

    private final ProductCareGuideRepository careGuideRepository;

    public CarePassportService(ProductCareGuideRepository careGuideRepository) {
        this.careGuideRepository = careGuideRepository;
    }

    /**
     * Tạo chuỗi snapshot hướng dẫn chăm sóc tại thời điểm mua để lưu vào OrderItem.
     * Khi Admin cập nhật sản phẩm sau này, hồ sơ chăm sóc của đơn cũ không bị thay đổi.
     */
    @Transactional(readOnly = true)
    public String buildSnapshot(Product product) {
        if (product == null) return null;
        ProductCareGuide g = careGuideRepository.findByProductId(product.getId()).orElse(null);

        String composition = (g != null && StringUtils.hasText(g.getComposition()))
                ? g.getComposition()
                : (StringUtils.hasText(product.getMaterial()) ? product.getMaterial() : "Chất liệu chọn lọc theo tiêu chuẩn NẾP");
        String washing = (g != null && StringUtils.hasText(g.getWashingGuide()))
                ? g.getWashingGuide()
                : "Giặt máy chế độ nhẹ dưới 30°C hoặc giặt tay nước lạnh, lộn trái sản phẩm.";
        String drying = (g != null && StringUtils.hasText(g.getDryingGuide()))
                ? g.getDryingGuide()
                : "Phơi nơi thoáng mát, tránh ánh nắng trực tiếp để giữ bền màu vải.";
        String ironing = (g != null && StringUtils.hasText(g.getIroningGuide()))
                ? g.getIroningGuide()
                : "Ủi ở nhiệt độ trung bình (dưới 150°C), ưu tiên bàn ủi hơi nước.";
        String storage = (g != null && StringUtils.hasText(g.getStorageGuide()))
                ? g.getStorageGuide()
                : "Treo móc bản rộng hoặc gấp gọn nơi khô ráo, tránh ẩm mốc.";
        String usage = (g != null && StringUtils.hasText(g.getUsageNotes()))
                ? g.getUsageNotes()
                : "Không dùng thuốc tẩy mạnh; giặt riêng đồ sáng màu và đậm màu.";

        return String.join("\n",
                "Thành phần: " + composition,
                "Giặt: " + washing,
                "Phơi: " + drying,
                "Ủi: " + ironing,
                "Bảo quản: " + storage,
                "Lưu ý: " + usage);
    }
}
