package com.example.search.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Deterministic domain dictionary used when no external AI service is configured. */
public class DictService {
    private final Map<String, Set<String>> groups = new LinkedHashMap<String, Set<String>>();
    public DictService() {
        groups.put("算力", new LinkedHashSet<String>(Arrays.asList("算力电力", "算电", "算电融合", "算力与电力协同", "算力与新能源协同")));
        groups.put("党建", new LinkedHashSet<String>(Arrays.asList("党建", "党组织", "基层党组织", "党的建设", "基层党建")));
        groups.put("密码", new LinkedHashSet<String>(Arrays.asList("弱口令", "弱密码", "默认密码", "账号安全")));
    }
    public List<String> expand(String keyword, Collection<String> excluded) {
        LinkedHashSet<String> result = new LinkedHashSet<String>();
        String value = keyword == null ? "" : keyword;
        for (Set<String> group : groups.values()) {
            boolean relevant = false;
            for (String term : group) if (value.contains(term)) { relevant = true; break; }
            if (relevant) for (String term : group) {
                if (!term.equals(value.trim()) && (excluded == null || !excluded.contains(term))) result.add(term);
            }
        }
        return new ArrayList<String>(result);
    }
    public List<String> words() {
        LinkedHashSet<String> all = new LinkedHashSet<String>();
        for (Set<String> group : groups.values()) all.addAll(group);
        return new ArrayList<String>(all);
    }
}
