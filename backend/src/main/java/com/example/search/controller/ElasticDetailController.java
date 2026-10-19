package com.example.search.controller;

import com.example.search.es.ElasticService;
import com.example.search.es.entity.EsQuery;
import com.example.search.es.entity.EsResult;
import java.io.IOException;
import java.util.List;

public class ElasticDetailController {
    private final ElasticService service;
    public ElasticDetailController(ElasticService service) {
        if (service == null) throw new IllegalArgumentException("service is required");
        this.service = service;
    }
    public EsResult querys(EsQuery query) throws IOException {
        if (query == null || query.getKeyword().isEmpty()) throw new IllegalArgumentException("keyword is required");
        if (query.getKeyword().length() > 200) throw new IllegalArgumentException("keyword is too long");
        return service.search(query);
    }
    public List<String> aiExpandOnly(String keyword, List<String> excludedWords) {
        return service.expandOnly(keyword, excludedWords);
    }
}
