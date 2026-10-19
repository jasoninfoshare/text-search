package com.example.search.service;

import java.util.List;

public class SemanticService {
    private final DictService dictionary;
    public SemanticService(DictService dictionary) {
        if (dictionary == null) throw new IllegalArgumentException("dictionary is required");
        this.dictionary = dictionary;
    }
    public List<String> related(String keyword, List<String> excludedWords) {
        return dictionary.expand(keyword, excludedWords);
    }
    public double overlapScore(String text, List<String> terms) {
        if (text == null || terms == null || terms.isEmpty()) return 0.0;
        int hits = 0;
        for (String term : terms) if (term != null && text.contains(term)) hits++;
        return hits * 1.0 / terms.size();
    }
}
