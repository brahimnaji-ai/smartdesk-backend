package ai.brahim.smartdesk.category.service;

import ai.brahim.smartdesk.category.domain.CategoryEntity;
import ai.brahim.smartdesk.category.repository.CategoryRepository;
import ai.brahim.smartdesk.category.repository.JdbcCategoryManagementRepository;
import ai.brahim.smartdesk.shared.web.AdminOperationException;
import jakarta.persistence.EntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.sql.SQLException;

@Service
public class CategoryManagementService {
    private final CategoryRepository categoryRepository;
    private final JdbcCategoryManagementRepository jdbcCategoryManagementRepository;
    private final EntityManager entityManager;

    public CategoryManagementService(CategoryRepository categoryRepository,
                                     JdbcCategoryManagementRepository jdbcCategoryManagementRepository,
                                     EntityManager entityManager) {
        this.categoryRepository = categoryRepository;
        this.jdbcCategoryManagementRepository = jdbcCategoryManagementRepository;
        this.entityManager = entityManager;
    }

    @Transactional(readOnly = true)
    public List<CategoryView> findAll() {
        return categoryRepository.findAll().stream().map(CategoryView::from).toList();
    }

    @Transactional(readOnly = true)
    public CategoryView findById(Long categoryId) {
        return categoryRepository.findById(categoryId).map(CategoryView::from)
                .orElseThrow(() -> new AdminOperationException("CATEGORY_NOT_FOUND", "Category not found", HttpStatus.NOT_FOUND));
    }

    @Transactional
    public CategoryView create(String code, String name) {
        String normalizedCode = normalizeCode(code);
        try {
            return CategoryView.from(categoryRepository.saveAndFlush(
                    CategoryEntity.create(normalizedCode, normalizeName(name))));
        } catch (DataIntegrityViolationException exception) {
            if (!isUniqueConstraintViolation(exception)) throw exception;
            throw new AdminOperationException("DUPLICATE_CATEGORY_CODE",
                    "A category with this code already exists", HttpStatus.CONFLICT);
        }
    }

    @Transactional
    public CategoryView rename(Long categoryId, String name) {
        CategoryEntity category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new AdminOperationException("CATEGORY_NOT_FOUND", "Category not found", HttpStatus.NOT_FOUND));
        category.rename(normalizeName(name));
        return CategoryView.from(categoryRepository.saveAndFlush(category));
    }

    @Transactional
    public void deactivate(Long actorId, Long categoryId) {
        jdbcCategoryManagementRepository.deactivateCategory(actorId, categoryId);
        entityManager.clear();
    }

    @Transactional
    public void activate(Long actorId, Long categoryId) {
        jdbcCategoryManagementRepository.activateCategory(actorId, categoryId);
        entityManager.clear();
    }

    private static String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private static String normalizeName(String name) {
        return name.trim();
    }

    private static boolean isUniqueConstraintViolation(Throwable throwable) {
        for (Throwable current = throwable; current != null; current = current.getCause()) {
            if (current instanceof SQLException sqlException && Math.abs(sqlException.getErrorCode()) == 1) {
                return true;
            }
        }
        return false;
    }

    public record CategoryView(Long categoryId, String code, String name, boolean active) {
        static CategoryView from(CategoryEntity category) {
            return new CategoryView(category.getCategoryId(), category.getCode(), category.getName(),
                    "Y".equals(category.getActive()));
        }
    }
}

