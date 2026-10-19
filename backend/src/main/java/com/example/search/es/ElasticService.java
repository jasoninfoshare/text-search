package com.example.search.es;

import com.example.search.es.entity.EsQuery;
import com.example.search.es.entity.EsResult;
import java.io.IOException;
import java.util.List;

public interface ElasticService {
    EsResult search(EsQuery query) throws IOException;
    List<String> expandOnly(String keyword, List<String> excludedWords);
    List<String> hotWords(int size);
}
