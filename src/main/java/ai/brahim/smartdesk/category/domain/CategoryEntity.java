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
}

