package com.pathfinder.backend.resource.entity;

import com.pathfinder.backend.academic.audience.Targeted;
import com.pathfinder.backend.academic.subject.entity.Subject;
import com.pathfinder.backend.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "study_materials")
public class StudyMaterial implements Targeted {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "title", nullable = false, length = 200)
    private String title;
    @Column(name = "description")
    private String description;
    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;
    @Column(name = "file_path", nullable = false, length = 500)
    private String filePath;
    @Column(name = "file_type", nullable = false, length = 100)
    private String fileType;
    @Column(name = "file_size", nullable = false)
    private Long fileSize;
    @Column(name = "category", length = 100)
    private String category;
    @Column(name = "is_published", nullable = false)
    private boolean published;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "uploaded_by", nullable = false)
    private User uploadedBy;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id")
    private Subject subject;

    @Column(name = "audience", nullable = false, length = 20)
    private String audience = Targeted.ALL;

    @Column(name = "target_batch_year")
    private Short targetBatchYear;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected StudyMaterial() {}

    public StudyMaterial(String title, String description, String fileName,
            String filePath, String fileType, Long fileSize, String category, User uploadedBy) {
        this.title = title;
        this.description = description;
        this.fileName = fileName;
        this.filePath = filePath;
        this.fileType = fileType;
        this.fileSize = fileSize;
        this.category = category;
        this.uploadedBy = uploadedBy;
    }

    public UUID getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getFileName() { return fileName; }
    public String getFilePath() { return filePath; }
    public String getFileType() { return fileType; }
    public Long getFileSize() { return fileSize; }
    public String getCategory() { return category; }
    public boolean isPublished() { return published; }
    public OffsetDateTime getCreatedAt() { return createdAt; }

    public void update(String title, String description, String fileName,
            String filePath, String fileType, Long fileSize, String category) {
        this.title = title;
        this.description = description;
        this.fileName = fileName;
        this.filePath = filePath;
        this.fileType = fileType;
        this.fileSize = fileSize;
        this.category = category;
    }

    public void setPublished(boolean published) { this.published = published; }

    @Override public String getAudience() { return audience; }
    @Override public Short getTargetBatchYear() { return targetBatchYear; }
    @Override public Subject getSubject() { return subject; }
    @Override public void target(String audience, Subject subject, Short batchYear) {
        this.audience = audience;
        this.subject = subject;
        this.targetBatchYear = batchYear;
    }
}
