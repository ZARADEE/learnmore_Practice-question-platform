package com.quiz.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

@Document(collection = "data_import_metadata")
public class ImportMetadata {

    @Id
    private String id;

    @Field("collection_name")
    private String collectionName;  // 对应的业务集合名，如question, course等

    @Field("last_imported")
    private Long lastImported;     // 上次导入的时间戳（毫秒）

    @Field("created_at")
    private Long createdAt;         // 记录创建时间

    @Field("updated_at")
    private Long updatedAt;         // 记录更新时间

    // 无参构造函数
    public ImportMetadata() {
        long now = System.currentTimeMillis();
        this.createdAt = now;
        this.updatedAt = now;
    }

    // 带参数的构造函数
    public ImportMetadata(String collectionName, long lastImported) {
        this();
        this.collectionName = collectionName;
        this.lastImported = lastImported;
    }

    // Getter 和 Setter 方法
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCollectionName() {
        return collectionName;
    }

    public void setCollectionName(String collectionName) {
        this.collectionName = collectionName;
    }

    public Long getLastImported() {
        return lastImported;
    }

    public void setLastImported(Long lastImported) {
        this.lastImported = lastImported;
    }

    public Long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Long createdAt) {
        this.createdAt = createdAt;
    }

    public Long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Long updatedAt) {
        this.updatedAt = updatedAt;
    }
}