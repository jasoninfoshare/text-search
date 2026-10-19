package com.example.search.es.entity;

import java.util.ArrayList;
import java.util.List;

public class EsQuery {
    private String keyword = "";
    private String type = "";
    private String department = "";
    private boolean aiExpand;
    private int pageNum = 1;
    private int pageSize = 20;
    private final List<String> excludedWords = new ArrayList<String>();

    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword == null ? "" : keyword.trim(); }
    public String getType() { return type; }
    public void setType(String type) { this.type = type == null ? "" : type; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department == null ? "" : department; }
    public boolean isAiExpand() { return aiExpand; }
    public void setAiExpand(boolean aiExpand) { this.aiExpand = aiExpand; }
    public int getPageNum() { return Math.max(1, pageNum); }
    public void setPageNum(int pageNum) { this.pageNum = pageNum; }
    public int getPageSize() { return Math.min(100, Math.max(1, pageSize)); }
    public void setPageSize(int pageSize) { this.pageSize = pageSize; }
    public List<String> getExcludedWords() { return excludedWords; }
    public String[] terms() {
        String value = keyword.replaceAll("[,，、;；　]+", " ");
        return value.trim().isEmpty() ? new String[0] : value.trim().split("\\s+");
    }
}
