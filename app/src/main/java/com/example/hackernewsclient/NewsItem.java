package com.example.hackernewsclient;

/**
 * 新闻数据模型类
 * 对应 Hacker News API 返回的 JSON 数据结构
 * Gson 会自动将 JSON 字段映射到这里的属性
 */
public class NewsItem {
    private int id;           // 新闻ID
    private String title;     // 标题
    private String by;        // 作者
    private long time;        // 发布时间（Unix时间戳）
    private int score;        // 分数
    private String url;       // 原文链接（可能为null）
    private String text;      // 正文（可能为null）
    
    // 无参构造函数（Gson需要）
    public NewsItem() {}
    
    // 带参构造函数
    public NewsItem(int id, String title, String by, long time, int score) {
        this.id = id;
        this.title = title;
        this.by = by;
        this.time = time;
        this.score = score;
    }
    
    // Getter 和 Setter 方法
    public int getId() {
        return id;
    }
    
    public void setId(int id) {
        this.id = id;
    }
    
    public String getTitle() {
        return title;
    }
    
    public void setTitle(String title) {
        this.title = title;
    }
    
    public String getBy() {
        return by;
    }
    
    public void setBy(String by) {
        this.by = by;
    }
    
    public long getTime() {
        return time;
    }
    
    public void setTime(long time) {
        this.time = time;
    }
    
    public int getScore() {
        return score;
    }
    
    public void setScore(int score) {
        this.score = score;
    }
    
    public String getUrl() {
        return url;
    }
    
    public void setUrl(String url) {
        this.url = url;
    }
    
    public String getText() {
        return text;
    }
    
    public void setText(String text) {
        this.text = text;
    }
    
    /**
     * 将 Unix 时间戳转换为可读的时间字符串
     */
    public String getFormattedTime() {
        // 将秒转换为毫秒
        long timestamp = time * 1000;
        long currentTime = System.currentTimeMillis();
        long diff = currentTime - timestamp;
        
        // 计算时间差
        long seconds = diff / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        long days = hours / 24;
        
        if (days > 0) {
            return days + "天前";
        } else if (hours > 0) {
            return hours + "小时前";
        } else if (minutes > 0) {
            return minutes + "分钟前";
        } else {
            return "刚刚";
        }
    }
}