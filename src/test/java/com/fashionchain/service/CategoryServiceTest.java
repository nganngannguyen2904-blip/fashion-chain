package com.fashionchain.service;

import com.fashionchain.entity.Category;
import com.fashionchain.exception.BusinessException;
import com.fashionchain.repository.CategoryRepository;
import com.fashionchain.repository.ProductRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CategoryServiceTest {

    CategoryRepository categories = mock(CategoryRepository.class);
    ProductRepository products = mock(ProductRepository.class);
    CategoryService service = new CategoryService(categories, products);

    @Test
    void create_duplicateName_getsUniqueSlug() {
        when(categories.existsBySlug("ao-thun")).thenReturn(true);
        when(categories.save(any())).thenAnswer(i -> i.getArgument(0));
        Category c = service.create("  Áo thun ");
        assertThat(c.getName()).isEqualTo("Áo thun");
        assertThat(c.getSlug()).isEqualTo("ao-thun-2");
    }

    @Test
    void delete_withProducts_throws() {
        Category c = new Category();
        c.setId(1L);
        when(categories.findById(1L)).thenReturn(Optional.of(c));
        when(products.existsByCategoryId(1L)).thenReturn(true);
        assertThatThrownBy(() -> service.delete(1L)).isInstanceOf(BusinessException.class);
        verify(categories, never()).delete(any());
    }

    @Test
    void delete_empty_ok() {
        Category c = new Category();
        c.setId(2L);
        when(categories.findById(2L)).thenReturn(Optional.of(c));
        service.delete(2L);
        verify(categories).delete(c);
    }
}
