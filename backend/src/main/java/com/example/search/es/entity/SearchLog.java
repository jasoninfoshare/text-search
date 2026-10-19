package com.example.search.es.entity;

import java.time.Instant;

public class SearchLog {
    private final String keyword;
    private final long hits;
    private final Instant createdAt;
    public SearchLog(String keyword, long hits, Instant createdAt) {
        if (keyword == null || keyword.trim().isEmpty()) throw new IllegalArgumentException("keyword is required");
        this.keyword = keyword.trim(); this.hits = hits; this.createdAt = createdAt;
    }
    public String getKeyword() { return keyword; }
    public long getHits() { return hits; }
    public Instant getCreatedAt() { return createdAt; }
    public String toLine() { return createdAt + "\t" + hits + "\t" + keyword; }
}
