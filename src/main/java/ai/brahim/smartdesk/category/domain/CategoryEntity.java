package ai.brahim.smartdesk.category.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "CATEGORIES", schema = "SMARTDESK_OWNER")
public class CategoryEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "CATEGORY_ID", nullable = false, precision = 19, updatable = false)
    private Long categoryId;

    @Column(name = "CODE", nullable = false, length = 30, updatable = false)
    private String code;

    @Column(name = "NAME", nullable = false, length = 100)
    private String name;

    @Column(name = "IS_ACTIVE", nullable = false, length = 1, insertable = false, updatable = false)
    private String active;

    protected CategoryEntity() { }

    public static CategoryEntity create(String code, String name) {
        CategoryEntity category = new CategoryEntity();
        category.code = code;
        category.name = name;
        category.active = "Y";
        return category;
    }

    public void rename(String name) { this.name = name; }

    public Long getCategoryId() { return categoryId; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getActive() { return active; }
}

