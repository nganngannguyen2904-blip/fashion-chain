package com.fashionchain.service;

import com.fashionchain.entity.Product;
import com.fashionchain.entity.Wishlist;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.ProductRepository;
import com.fashionchain.repository.UserRepository;
import com.fashionchain.repository.WishlistRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public WishlistService(WishlistRepository wishlistRepository, ProductRepository productRepository,
                           UserRepository userRepository) {
        this.wishlistRepository = wishlistRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<Wishlist> list(Long userId) {
        return wishlistRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .filter(w -> w.getProduct().isActive())
                .toList();
    }

    @Transactional(readOnly = true)
    public long count(Long userId) {
        return wishlistRepository.countByUserIdAndProductActiveTrue(userId);
    }

    @Transactional(readOnly = true)
    public Set<Long> productIds(Long userId) {
        return wishlistRepository.findProductIdsByUserId(userId);
    }

    @Transactional
    public boolean toggle(Long userId, Long productId) {
        var existing = wishlistRepository.findByUserIdAndProductId(userId, productId);
        if (existing.isPresent()) {
            wishlistRepository.delete(existing.get());
            return false;
        }
        add(userId, productId);
        return true;
    }

    @Transactional
    public void add(Long userId, Long productId) {
        Product product = productRepository.findById(productId)
                .filter(Product::isActive)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Sản phẩm không tồn tại hoặc đã ngừng bán"));
        if (wishlistRepository.existsByUserIdAndProductId(userId, productId)) {
            return;
        }
        Wishlist w = new Wishlist();
        w.setUser(userRepository.getReferenceById(userId));
        w.setProduct(product);
        wishlistRepository.save(w);
    }

    @Transactional
    public void remove(Long userId, Long productId) {
        wishlistRepository.findByUserIdAndProductId(userId, productId)
                .ifPresent(wishlistRepository::delete);
    }
}
