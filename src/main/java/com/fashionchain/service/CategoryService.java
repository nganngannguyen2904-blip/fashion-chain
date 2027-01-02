package com.fashionchain.service;

import com.fashionchain.entity.Category;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.CategoryRepository;
import com.fashionchain.repository.ProductRepository;
import com.fashionchain.util.SlugUtil;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public CategoryService(CategoryRepository categoryRepository, ProductRepository productRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    public List<Category> findAll() {
        return categoryRepository.findAll(Sort.by("id"));
    }

    public Category get(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy danh mục"));
    }

    @Transactional
    public Category create(String name) {
        return create(name, null);
    }

    @Transactional
    public Category create(String name, String description) {
        Category c = new Category();
        c.setName(name.trim());
        c.setDescription(StringUtils.hasText(description) ? description.trim() : null);
        c.setSlug(SlugUtil.unique(name, categoryRepository::existsBySlug));
        return categoryRepository.save(c);
    }

    /** Giữ nguyên slug khi đổi tên để link cũ không chết. */
    @Transactional
    public void update(Long id, String name) {
        update(id, name, get(id).getDescription());
    }

    @Transactional
    public void update(Long id, String name, String description) {
        Category c = get(id);
        c.setName(name.trim());
        c.setDescription(StringUtils.hasText(description) ? description.trim() : null);
    }

    @Transactional
    public void delete(Long id) {
        Category c = get(id);
        if (productRepository.existsByCategoryId(id)) {
            throw new BusinessException("Danh mục đang có sản phẩm, không thể xóa");
        }
        categoryRepository.delete(c);
    }
}
