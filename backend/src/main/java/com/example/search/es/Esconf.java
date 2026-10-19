package com.example.search.es;

public class Esconf {
    private String host = "localhost";
    private int port = 9200;
    private String scheme = "http";
    public String getHost() { return host; }
    public void setHost(String host) { this.host = host; }
    public int getPort() { return port; }
    public void setPort(int port) {
        if (port < 1 || port > 65535) throw new IllegalArgumentException("invalid port");
        this.port = port;
    }
    public String getScheme() { return scheme; }
    public void setScheme(String scheme) { this.scheme = scheme; }
    public String endpoint() { return scheme + "://" + host + ":" + port; }
}
