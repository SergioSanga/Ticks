package com.ticks.file.entity;

import com.ticks.file.enums.FileTypeEnum;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Entity
@SQLDelete(sql = "UPDATE file_items SET deleted = true, deleted_at = NOW() WHERE id = ?")
@SQLRestriction("deleted = false")
@Table(name = "file_items", indexes = {
    @Index(name = "idx_file_items_workspace", columnList = "workspace_id"),
    @Index(name = "idx_file_items_parent", columnList = "parent_id"),
    @Index(name = "idx_file_items_created_by", columnList = "created_by")
})
public class FileItemEntity extends Audit {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "workspace_id", nullable = false)
    private UUID workspaceId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private FileItemEntity parent;

    @OneToMany(mappedBy = "parent")
    private Set<FileItemEntity> children = new HashSet<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FileTypeEnum type = FileTypeEnum.FILE;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(name = "created_by", nullable = false)
    private UUID createdBy;

    @Column(nullable = false)
    private Boolean favorite = false;

    @Column(name = "content_deleted", nullable = false)
    private Boolean contentDeleted = false;

    @Column(name = "file_size")
    private Long fileSize;

    @Column(name = "mime_type", length = 100)
    private String mimeType;

    @Column(name = "storage_path", length = 500)
    private String storagePath;

    @Column(length = 500)
    private String url;

    @Column(name = "thumbnail_url", length = 500)
    private String thumbnailUrl;

    @Column(length = 50)
    private String category;

    @Column(length = 20)
    private String color;

    @Column(length = 50)
    private String icon;

    public FileItemEntity() {}

    public FileItemEntity(UUID workspaceId, FileTypeEnum type, String name, UUID createdBy, FileItemEntity parent) {
        this.workspaceId = workspaceId;
        this.type = type;
        this.name = name;
        this.createdBy = createdBy;
        this.parent = parent;
    }

    public UUID getId() { return id; }
    public UUID getWorkspaceId() { return workspaceId; }
    public FileItemEntity getParent() { return parent; }
    public Set<FileItemEntity> getChildren() { return children; }
    public FileTypeEnum getType() { return type; }
    public String getName() { return name; }
    public UUID getCreatedBy() { return createdBy; }
    public Boolean getFavorite() { return favorite; }
    public Boolean getContentDeleted() { return contentDeleted; }
    public Long getFileSize() { return fileSize; }
    public String getMimeType() { return mimeType; }
    public String getStoragePath() { return storagePath; }
    public String getUrl() { return url; }
    public String getThumbnailUrl() { return thumbnailUrl; }
    public String getCategory() { return category; }
    public String getColor() { return color; }
    public String getIcon() { return icon; }

    public void rename(String name) { this.name = name; }

    public void moveTo(FileItemEntity parent) { this.parent = parent; }

    public void updateAppearance(String color, String icon) {
        this.color = color;
        this.icon = icon;
    }

    public void assignCategory(String category) { this.category = category; }

    public void markFavorite() { this.favorite = true; }

    public void unmarkFavorite() { this.favorite = false; }

    public void attachContent(Long fileSize, String mimeType, String storagePath, String url) {
        this.fileSize = fileSize;
        this.mimeType = mimeType;
        this.storagePath = storagePath;
        this.url = url;
    }

    public void updateThumbnail(String thumbnailUrl) { this.thumbnailUrl = thumbnailUrl; }

    public void markContentDeleted() { this.contentDeleted = true; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        FileItemEntity that = (FileItemEntity) o;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
