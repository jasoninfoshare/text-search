package com.example.search.es.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class EsResult {
    private final long total;
    private final List<EsDoc> rows;
    private final List<String> expansionWords;
    private EsResult(long total, List<EsDoc> rows, List<String> expansionWords) {
        this.total = total; this.rows = new ArrayList<EsDoc>(rows);
        this.expansionWords = new ArrayList<String>(expansionWords);
    }
    public static EsResult of(long total, List<EsDoc> rows, List<String> expansionWords) {
        return new EsResult(total, rows, expansionWords);
    }
    public long getTotal() { return total; }
    public List<EsDoc> getRows() { return Collections.unmodifiableList(rows); }
    public List<String> getExpansionWords() { return Collections.unmodifiableList(expansionWords); }
}
