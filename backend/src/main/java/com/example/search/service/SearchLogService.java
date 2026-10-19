package com.example.search.service;

import com.example.search.es.entity.SearchLog;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SearchLogService {
    private final Path file;
    private final List<SearchLog> entries = new ArrayList<SearchLog>();
    public SearchLogService(Path file) { this.file = file; }
    public synchronized SearchLog record(String keyword, long hits) throws IOException {
        SearchLog log = new SearchLog(keyword, hits, Instant.now());
        entries.add(log);
        if (file != null) {
            if (file.getParent() != null) Files.createDirectories(file.getParent());
            Files.write(file, Collections.singletonList(log.toLine()), StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        }
        return log;
    }
    public synchronized List<SearchLog> recent(int limit) {
        int from = Math.max(0, entries.size() - Math.max(0, limit));
        return new ArrayList<SearchLog>(entries.subList(from, entries.size()));
    }
}
