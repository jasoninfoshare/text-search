package com.example.search.controller;

import com.example.search.service.DictService;
import java.util.List;

public class DictController {
    private final DictService service;
    public DictController(DictService service) { this.service = service; }
    public List<String> dictWords() { return service.words(); }
    public List<String> relatedSearches(String keyword) { return service.expand(keyword, null); }
}
