package com.ecommerce;

import com.ecommerce.dto.request.CategoryRequest;
import com.ecommerce.entity.Category;
import com.ecommerce.repository.CategoryRepository;
import com.ecommerce.service.CategoryService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryNameTests {

    @Mock
    private CategoryRepository categoryRepository;

    @Test
    void createUsesCanonicalCategoryNameOnly() {
        CategoryRequest request = new CategoryRequest();
        request.setCategoryName("Electronics");

        when(categoryRepository.existsByCategoryName("Electronics"))
                .thenReturn(false);
        when(categoryRepository.save(org.mockito.ArgumentMatchers.any(Category.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CategoryService service = new CategoryService(categoryRepository);

        assertEquals("Electronics",
                service.createCategory(request).getCategoryName());
        verify(categoryRepository).save(org.mockito.ArgumentMatchers.argThat(
                category -> "Electronics".equals(category.getCategoryName())));
    }

    @Test
    void duplicateCategoryNameCreateIsRejected() {
        CategoryRequest request = new CategoryRequest();
        request.setCategoryName("Electronics");

        when(categoryRepository.existsByCategoryName("Electronics"))
                .thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> new CategoryService(categoryRepository)
                        .createCategory(request));
    }

    @Test
    void updateUsesNewCanonicalCategoryName() {
        Category existing = new Category();
        existing.setId(1L);
        existing.setCategoryName("Old Name");

        CategoryRequest request = new CategoryRequest();
        request.setCategoryName("New Name");

        when(categoryRepository.findById(1L))
                .thenReturn(Optional.of(existing));
        when(categoryRepository.findByCategoryName("New Name"))
                .thenReturn(Optional.empty());
        when(categoryRepository.save(existing))
                .thenReturn(existing);

        CategoryService service = new CategoryService(categoryRepository);

        assertEquals("New Name",
                service.updateCategory(1L, request).getCategoryName());
        assertEquals("New Name", existing.getCategoryName());
    }
}
