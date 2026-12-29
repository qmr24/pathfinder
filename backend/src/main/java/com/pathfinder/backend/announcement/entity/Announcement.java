package com.pathfinder.backend.announcement.entity;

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
@Table(name = "announcements")
public class Announcement {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "title", nullable = false, length = 200)
    private String title;
    @Column(name = "content", nullable = false)
    private String content;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "published_by", nullable = false)
    private User publishedBy;
    @Column(name = "is_published", nullable = false)
    private boolean published;
    @Column(name = "published_at")
    private OffsetDateTime publishedAt;
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
    @Column(name = "expires_at")
    private OffsetDateTime expiresAt;

    protected Announcement() {}

    public Announcement(String title, String content, User publishedBy, OffsetDateTime expiresAt) {
        this.title = title;
        this.content = content;
        this.publishedBy = publishedBy;
        this.expiresAt = expiresAt;
        this.published = false;
    }

    public UUID getId() { return id; }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public boolean isPublished() { return published; }
    public OffsetDateTime getPublishedAt() { return publishedAt; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getExpiresAt() { return expiresAt; }

    public void update(String title, String content, OffsetDateTime expiresAt) {
        this.title = title;
        this.content = content;
        this.expiresAt = expiresAt;
    }

    public void publish() {
        this.published = true;
        this.publishedAt = OffsetDateTime.now();
    }

    public void unpublish() {
        this.published = false;
        this.publishedAt = null;
    }
}
