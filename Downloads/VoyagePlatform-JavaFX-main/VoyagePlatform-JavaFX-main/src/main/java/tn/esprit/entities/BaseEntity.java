package tn.esprit.entities;

import java.time.LocalDateTime;

/**
 * Every entity extends this.
 */
public abstract class BaseEntity {

    protected int           id;
    protected LocalDateTime createdAt;
    protected LocalDateTime updatedAt;

    public BaseEntity() {
        this.createdAt = LocalDateTime.now();
    }

    public int getId()                         { return id; }
    public void setId(int id)                  { this.id = id; }

    public LocalDateTime getCreatedAt()               { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt()               { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}