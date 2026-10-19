package com.example.search.es.entity;

import java.time.LocalDateTime;

/** A searchable document independent of a particular Elasticsearch client version. */
public class EsDoc {
    private String id;
    private String title;
    private String content;
    private String type;
    private String department;
    private LocalDateTime createTime;

    public EsDoc() { }
    public EsDoc(String id, String title, String content, String type, String department, LocalDateTime createTime) {
        this.id = id; this.title = title; this.content = content; this.type = type;
        this.department = department; this.createTime = createTime;
    }
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
    public boolean contains(String term) {
        return term != null && !term.isEmpty() && ((title == null ? "" : title) + " " + (content == null ? "" : content)).contains(term);
    }
}
