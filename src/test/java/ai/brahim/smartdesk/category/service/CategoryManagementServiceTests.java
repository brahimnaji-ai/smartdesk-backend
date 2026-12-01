package ai.brahim.smartdesk.category.service;

import ai.brahim.smartdesk.category.domain.CategoryEntity;
import ai.brahim.smartdesk.category.repository.CategoryRepository;
import ai.brahim.smartdesk.category.repository.JdbcCategoryManagementRepository;
import ai.brahim.smartdesk.shared.web.AdminOperationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import java.sql.SQLException;
import jakarta.persistence.EntityManager;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CategoryManagementServiceTests {
    private CategoryRepository categories;
    private JdbcCategoryManagementRepository jdbcCategories;
    private CategoryManagementService service;

    @BeforeEach
    void setUp() {
        categories = mock(CategoryRepository.class);
        jdbcCategories = mock(JdbcCategoryManagementRepository.class);
        service = new CategoryManagementService(categories, jdbcCategories, mock(EntityManager.class));
    }

    @Test
    void normalizesCategoryCodeBeforePersisting() {
        CategoryEntity category = CategoryEntity.create("NETWORK_TOOLS", "Network tools");
        when(categories.saveAndFlush(any(CategoryEntity.class))).thenReturn(category);

        CategoryManagementService.CategoryView view = service.create(" network_tools ", " Network tools ");

        assertEquals("NETWORK_TOOLS", view.code());
        assertEquals("Network tools", view.name());
        assertTrue(view.active());
    }

    @Test
    void translatesDuplicateCategoryCodeToConflict() {
        when(categories.saveAndFlush(any(CategoryEntity.class)))
                .thenThrow(new DataIntegrityViolationException("unique code", new SQLException("unique", "23000", 1)));

        AdminOperationException exception = assertThrows(AdminOperationException.class,
                () -> service.create("NETWORK", "Network"));

        assertEquals("DUPLICATE_CATEGORY_CODE", exception.getCode());
    }

    @Test
    void categoryDeactivationUsesDependencyCheckedOraclePackage() {
        service.deactivate(1L, 8L);

        verify(jdbcCategories).deactivateCategory(1L, 8L);
        verifyNoInteractions(categories);
    }
}

