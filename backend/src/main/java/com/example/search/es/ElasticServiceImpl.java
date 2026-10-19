package com.example.search.es;

import com.example.search.es.entity.EsDoc;
import com.example.search.es.entity.EsQuery;
import com.example.search.es.entity.EsResult;
import com.example.search.service.SearchLogService;
import com.example.search.service.SemanticService;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Search implementation with a real in-memory index and persistent query log. */
public class ElasticServiceImpl implements ElasticService {
    private final List<EsDoc> documents = new ArrayList<EsDoc>();
    private final SemanticService semantic;
    private final SearchLogService logs;
    private final Map<String, Integer> frequencies = new LinkedHashMap<String, Integer>();

    public ElasticServiceImpl(SemanticService semantic, SearchLogService logs) {
        this.semantic = semantic; this.logs = logs;
    }
    public synchronized void index(EsDoc document) {
        if (document == null || document.getId() == null) throw new IllegalArgumentException("document id is required");
        for (int i = 0; i < documents.size(); i++) if (document.getId().equals(documents.get(i).getId())) {
            documents.set(i, document); return;
        }
        documents.add(document);
    }
    public EsResult search(EsQuery query) throws IOException {
        List<EsDoc> matched = new ArrayList<EsDoc>();
        List<String> expansions = query.isAiExpand() ? semantic.related(query.getKeyword(), query.getExcludedWords()) : Collections.<String>emptyList();
        synchronized (this) {
            for (EsDoc doc : documents) {
                if (!query.getType().isEmpty() && !query.getType().equals(doc.getType())) continue;
                if (!query.getDepartment().isEmpty() && !query.getDepartment().equals(doc.getDepartment())) continue;
                boolean all = true;
                for (String term : query.terms()) if (!doc.contains(term)) { all = false; break; }
                if (all) matched.add(doc);
            }
        }
        Collections.sort(matched, new Comparator<EsDoc>() {
            public int compare(EsDoc a, EsDoc b) {
                LocalDateTime left = a.getCreateTime(), right = b.getCreateTime();
                if (left == null || right == null) return 0;
                return right.compareTo(left);
            }
        });
        int from = Math.min(matched.size(), (query.getPageNum() - 1) * query.getPageSize());
        int to = Math.min(matched.size(), from + query.getPageSize());
        List<EsDoc> page = new ArrayList<EsDoc>(matched.subList(from, to));
        synchronized (this) { frequencies.put(query.getKeyword(), hotCount(query.getKeyword()) + 1); }
        if (logs != null) logs.record(query.getKeyword(), matched.size());
        return EsResult.of(matched.size(), page, expansions);
    }
    private int hotCount(String keyword) {
        Integer value = frequencies.get(keyword);
        return value == null ? 0 : value.intValue();
    }
    public List<String> expandOnly(String keyword, List<String> excludedWords) {
        return semantic.related(keyword, excludedWords);
    }
    public synchronized List<String> hotWords(int size) {
        List<Map.Entry<String, Integer>> entries = new ArrayList<Map.Entry<String, Integer>>(frequencies.entrySet());
        Collections.sort(entries, new Comparator<Map.Entry<String, Integer>>() {
            public int compare(Map.Entry<String, Integer> a, Map.Entry<String, Integer> b) {
                int byCount = b.getValue().compareTo(a.getValue());
                return byCount != 0 ? byCount : a.getKey().compareTo(b.getKey());
            }
        });
        List<String> result = new ArrayList<String>();
        for (Map.Entry<String, Integer> entry : entries) {
            if (result.size() >= size) break;
            result.add(entry.getKey());
        }
        return result;
    }
}
