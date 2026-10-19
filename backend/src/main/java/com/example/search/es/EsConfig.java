package com.example.search.es;

public class EsConfig {
    private final Esconf configuration = new Esconf();
    private int connectTimeoutMillis = 3000;
    private int socketTimeoutMillis = 120000;
    public Esconf getConfiguration() { return configuration; }
    public int getConnectTimeoutMillis() { return connectTimeoutMillis; }
    public void setConnectTimeoutMillis(int value) {
        if (value < 1) throw new IllegalArgumentException("timeout must be positive");
        connectTimeoutMillis = value;
    }
    public int getSocketTimeoutMillis() { return socketTimeoutMillis; }
    public void setSocketTimeoutMillis(int value) {
        if (value < 1) throw new IllegalArgumentException("timeout must be positive");
        socketTimeoutMillis = value;
    }
}
