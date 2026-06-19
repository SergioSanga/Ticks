package com.ticks.message.model.entity;

import com.ticks.message.constants.FileTypeEnum;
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

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "file_items", indexes = {
    @Index(name = "idx_file_items_workspace", columnList = "workspace_id"),
    @Index(name = "idx_file_items_parent", columnList = "parent_id"),
    @Index(name = "idx_file_items_created_by", columnList = "created_by")
})
public class FileItemEntity extends Audit implements Auditable {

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

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getWorkspaceId() { return workspaceId; }
    public void setWorkspaceId(UUID workspaceId) { this.workspaceId = workspaceId; }

    public FileItemEntity getParent() { return parent; }
    public void setParent(FileItemEntity parent) { this.parent = parent; }

    public Set<FileItemEntity> getChildren() { return children; }
    public void setChildren(Set<FileItemEntity> children) { this.children = children; }

    public FileTypeEnum getType() { return type; }
    public void setType(FileTypeEnum type) { this.type = type; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public UUID getCreatedBy() { return createdBy; }
    public void setCreatedBy(UUID createdBy) { this.createdBy = createdBy; }

    public Boolean getFavorite() { return favorite; }
    public void setFavorite(Boolean favorite) { this.favorite = favorite; }

    public Boolean getContentDeleted() { return contentDeleted; }
    public void setContentDeleted(Boolean contentDeleted) { this.contentDeleted = contentDeleted; }

    public Long getFileSize() { return fileSize; }
    public void setFileSize(Long fileSize) { this.fileSize = fileSize; }

    public String getMimeType() { return mimeType; }
    public void setMimeType(String mimeType) { this.mimeType = mimeType; }

    public String getStoragePath() { return storagePath; }
    public void setStoragePath(String storagePath) { this.storagePath = storagePath; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public String getThumbnailUrl() { return thumbnailUrl; }
    public void setThumbnailUrl(String thumbnailUrl) { this.thumbnailUrl = thumbnailUrl; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    public String getIcon() { return icon; }
    public void setIcon(String icon) { this.icon = icon; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        FileItemEntity fileItem = (FileItemEntity) o;
        return id != null && Objects.equals(id, fileItem.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
