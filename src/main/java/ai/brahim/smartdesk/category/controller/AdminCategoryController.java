package ai.brahim.smartdesk.category.controller;

import ai.brahim.smartdesk.category.service.CategoryManagementService;
import ai.brahim.smartdesk.security.domain.SecurityUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/admin/categories")
@Validated
public class AdminCategoryController {
    private final CategoryManagementService categoryManagementService;

    public AdminCategoryController(CategoryManagementService categoryManagementService) {
        this.categoryManagementService = categoryManagementService;
    }

    @GetMapping
    List<CategoryManagementService.CategoryView> list() {
        return categoryManagementService.findAll();
    }

    @GetMapping("/{categoryId}")
    CategoryManagementService.CategoryView get(@PathVariable Long categoryId) {
        return categoryManagementService.findById(categoryId);
    }

    @PostMapping
    ResponseEntity<CategoryManagementService.CategoryView> create(@Valid @RequestBody CreateCategoryRequest request) {
        CategoryManagementService.CategoryView created = categoryManagementService.create(request.code(), request.name());
        return ResponseEntity.created(URI.create("/api/admin/categories/" + created.categoryId())).body(created);
    }

    @PutMapping("/{categoryId}")
    CategoryManagementService.CategoryView rename(@PathVariable Long categoryId,
                                                   @Valid @RequestBody RenameCategoryRequest request) {
        return categoryManagementService.rename(categoryId, request.name());
    }

    @PostMapping("/{categoryId}/activate")
    ResponseEntity<Void> activate(@AuthenticationPrincipal SecurityUser actor, @PathVariable Long categoryId) {
        categoryManagementService.activate(actor.userId(), categoryId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{categoryId}/deactivate")
    ResponseEntity<Void> deactivate(@AuthenticationPrincipal SecurityUser actor, @PathVariable Long categoryId) {
        categoryManagementService.deactivate(actor.userId(), categoryId);
        return ResponseEntity.noContent().build();
    }

    public record CreateCategoryRequest(@NotBlank @Pattern(regexp = "[A-Za-z][A-Za-z0-9_]{0,29}") String code,
                                        @NotBlank @Size(max = 100) String name) { }

    public record RenameCategoryRequest(@NotBlank @Size(max = 100) String name) { }
}

