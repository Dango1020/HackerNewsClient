package com.example.hackernewsclient;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 主Activity - 第二节课：ExecutorService 组织后台任务演示版本
 * 用于课堂学习和代码理解
 * 重点演示：为什么不能总是随手 new Thread，如何使用 ExecutorService 规范管理后台线程
 */
public class MainActivity extends AppCompatActivity {
    
    // 日志标签
    private static final String TAG = "ExecutorDemo";
    
    // 视图组件
    private Button btnStartRequest;     // 开始请求按钮
    private TextView tvStatus;          // 状态显示TextView
    private RecyclerView recyclerView;  // 新闻列表（保留结构，本次不刷新）
    
    // 工具实例
    private OkHttpClient okHttpClient;  // OkHttp客户端
    private Gson gson;                  // Gson实例
    
    // 线程池管理
    private ExecutorService executorService;  // 单线程线程池
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        
        // ========== 初始化阶段 ==========
        Log.d(TAG, "=== 应用启动完成 ===");
        Log.d(TAG, "当前线程: " + Thread.currentThread().getName());
        
        // 初始化第三方库实例
        okHttpClient = new OkHttpClient();  // 创建OkHttp客户端
        gson = new Gson();                  // 创建Gson实例
        
        // 创建单线程线程池（第二节课重点）
        // 使用 newSingleThreadExecutor 而不是 newFixedThreadPool(3)
        // 原因：1. 便于课堂观察执行顺序 2. 避免多线程并发干扰演示
        executorService = Executors.newSingleThreadExecutor();
        Log.d(TAG, "已创建单线程线程池，线程池状态: " + executorService);
        
        // 初始化视图
        initViews();
        
        // 初始化RecyclerView（保留结构）
        initRecyclerView();
    }
    
    /**
     * 初始化视图
     */
    private void initViews() {
        btnStartRequest = findViewById(R.id.btn_load_news);
        tvStatus = findViewById(R.id.tv_status);
        recyclerView = findViewById(R.id.recycler_view);
        
        // 修改按钮文本
        btnStartRequest.setText("开始请求新闻数据（ExecutorService版）");
        
        // 设置按钮点击事件 - 演示ExecutorService组织后台任务
        btnStartRequest.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // ========== 主线程逻辑开始 ==========
                Log.d(TAG, "\n=== 第二节课：ExecutorService版本演示开始 ===");
                Log.d(TAG, "[主线程] 按钮点击事件开始，线程: " + Thread.currentThread().getName());
                
                // 1. 在主线程更新UI状态
                tvStatus.setText("已提交后台任务，正在请求中...");
                Log.d(TAG, "[主线程] 已更新UI状态：'已提交后台任务，正在请求中...'");
                
                // 2. 创建后台任务（Runnable对象）
                Log.d(TAG, "[主线程] 正在创建后台任务（Runnable）...");
                
                Runnable networkTask = new Runnable() {
                    @Override
                    public void run() {
                        // ========== 后台线程执行逻辑开始 ==========
                        // 注意：这段代码将在ExecutorService管理的线程中执行
                        Log.d(TAG, "[后台线程] ExecutorService正在执行任务，线程: " + Thread.currentThread().getName());
                        
                        try {
                            // 3. 在后台线程中执行网络请求
                            Log.d(TAG, "[后台线程] 开始请求新闻接口...");
                            
                            // 使用Hacker News API获取热门新闻ID（复用原有项目API）
                            String apiUrl = "https://hacker-news.firebaseio.com/v0/topstories.json";
                            Request request = new Request.Builder()
                                    .url(apiUrl)
                                    .build();
                            
                            // 执行同步网络请求（在后台线程中是安全的）
                            Response response = okHttpClient.newCall(request).execute();
                            
                            // 4. 处理响应
                            Log.d(TAG, "[后台线程] 收到响应，状态码: " + response.code());
                            
                            if (response.isSuccessful()) {
                                String responseBody = response.body().string();
                                Log.d(TAG, "[后台线程] 获取到原始返回结果，长度: " + responseBody.length() + " 字符");
                                
                                // 解析JSON数据（复用原有项目Gson解析）
                                Type listType = new TypeToken<List<Integer>>(){}.getType();
                                List<Integer> newsIds = gson.fromJson(responseBody, listType);
                                
                                // 只取前3条用于演示（简化处理）
                                int count = Math.min(3, newsIds.size());
                                Log.d(TAG, "[后台线程] 解析成功，共获取到 " + newsIds.size() + " 条新闻ID，展示前 " + count + " 条");
                                
                                // 打印新闻ID到Logcat
                                for (int i = 0; i < count; i++) {
                                    Log.d(TAG, "[后台线程] 新闻ID[" + i + "] = " + newsIds.get(i));
                                }
                                
                                // 5. 切回主线程更新UI
                                Log.d(TAG, "[后台线程] 请求完成，准备切回主线程更新UI...");
                                
                                runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        // ========== 主线程UI更新逻辑开始 ==========
                                        Log.d(TAG, "[主线程] 已回到主线程更新UI，线程: " + Thread.currentThread().getName());
                                        
                                        // 更新UI状态
                                        tvStatus.setText("请求完成！请查看Logcat日志");
                                        Log.d(TAG, "[主线程] 已更新UI状态：'请求完成！请查看Logcat日志'");
                                        
                                        Log.d(TAG, "=== ExecutorService版本演示结束 ===\n");
                                        // ========== 主线程UI更新逻辑结束 ==========
                                    }
                                });
                                
                            } else {
                                Log.d(TAG, "[后台线程] 请求失败，状态码: " + response.code());
                                
                                // 切回主线程显示错误
                                runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        tvStatus.setText("请求失败，状态码: " + response.code());
                                        Log.d(TAG, "[主线程] 已更新UI显示错误状态");
                                    }
                                });
                            }
                            
                        } catch (IOException e) {
                            Log.e(TAG, "[后台线程] 网络请求异常", e);
                            
                            // 切回主线程显示异常
                            runOnUiThread(new Runnable() {
                                @Override
                                public void run() {
                                    tvStatus.setText("网络请求异常: " + e.getMessage());
                                    Log.d(TAG, "[主线程] 已更新UI显示异常信息");
                                }
                            });
                        }
                        // ========== 后台线程执行逻辑结束 ==========
                    }
                };
                
                // 3. 将任务提交给ExecutorService执行（第二节课核心）
                Log.d(TAG, "[主线程] 正在将任务提交给ExecutorService...");
                Log.d(TAG, "[主线程] 提交前，主线程不会阻塞，可以继续处理其他事件");
                
                executorService.execute(networkTask);
                
                Log.d(TAG, "[主线程] 任务已提交给ExecutorService，主线程继续执行...");
                Log.d(TAG, "[主线程] 可以继续响应用户点击、动画等UI操作");
                // ========== 主线程逻辑结束 ==========
            }
        });
    }
    
    /**
     * 初始化RecyclerView（保留原有结构，但不做完整刷新）
     */
    private void initRecyclerView() {
        // 设置布局管理器
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        recyclerView.setLayoutManager(layoutManager);
        
        // 创建空的适配器
        NewsAdapter newsAdapter = new NewsAdapter(new ArrayList<>());
        recyclerView.setAdapter(newsAdapter);
        
        Log.d(TAG, "RecyclerView初始化完成（本次演示不刷新列表）");
    }
    
    /**
     * Activity销毁时调用
     * 重要：必须释放线程池资源，避免内存泄漏
     */
    @Override
    protected void onDestroy() {
        super.onDestroy();
        
        Log.d(TAG, "=== Activity即将销毁，释放资源 ===");
        
        // 关闭线程池（第二节课重点：资源管理）
        if (executorService != null && !executorService.isShutdown()) {
            Log.d(TAG, "正在关闭ExecutorService线程池...");
            executorService.shutdown();  // 平缓关闭，不再接受新任务
            Log.d(TAG, "ExecutorService已关闭，现有任务会继续完成");
            
            // 为什么需要shutdown？
            // 1. 避免内存泄漏：线程是系统资源，不释放会一直占用
            // 2. 避免程序无法正常退出：后台线程会阻止JVM退出
            // 3. 规范资源管理：像关闭数据库连接一样关闭线程池
        }
        
        Log.d(TAG, "资源释放完成");
    }
}