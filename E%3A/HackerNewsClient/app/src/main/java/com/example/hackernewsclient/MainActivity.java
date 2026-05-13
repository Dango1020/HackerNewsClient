package com.example.hackernewsclient;

import android.os.Bundle;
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

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "HackerNewsDemo";
    private Button btnStartRequest;
    private TextView tvStatus;
    private RecyclerView recyclerView;

    private OkHttpClient okHttpClient;
    private Gson gson;
    private ExecutorService executorService;
    private NewsAdapter newsAdapter;
    private List<NewsItem> newsList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        okHttpClient = new OkHttpClient();
        gson = new Gson();
        executorService = Executors.newSingleThreadExecutor();

        initViews();
        initRecyclerView();
    }

    private void initViews() {
        btnStartRequest = findViewById(R.id.btn_load_news);
        tvStatus = findViewById(R.id.tv_status);
        recyclerView = findViewById(R.id.recycler_view);

        btnStartRequest.setOnClickListener(v -> {
            tvStatus.setText("正在请求新闻数据...");
            executorService.execute(this::fetchTopStories);
        });
    }

    private void initRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        newsAdapter = new NewsAdapter(newsList);
        recyclerView.setAdapter(newsAdapter);
    }

    // 请求新闻ID列表
    private void fetchTopStories() {
        try {
            String url = "https://hacker-news.firebaseio.com/v0/topstories.json";
            Request request = new Request.Builder().url(url).build();
            Response response = okHttpClient.newCall(request).execute();

            if (response.isSuccessful()) {
                String json = response.body().string();
                Type type = new TypeToken<List<Integer>>() {}.getType();
                List<Integer> ids = gson.fromJson(json, type);

                newsList.clear();
                int showCount = Math.min(ids.size(), 10);

                for (int i = 0; i < showCount; i++) {
                    fetchNewsDetail(ids.get(i));
                }

                runOnUiThread(() -> {
                    tvStatus.setText("请求完成，已加载 " + showCount + " 条新闻");
                    newsAdapter.notifyDataSetChanged();
                });
            }
        } catch (IOException e) {
            runOnUiThread(() -> tvStatus.setText("请求失败：" + e.getMessage()));
        }
    }

    // 获取单条新闻详情
    private void fetchNewsDetail(int id) {
        try {
            String url = "https://hacker-news.firebaseio.com/v0/item/" + id + ".json";
            Request request = new Request.Builder().url(url).build();
            Response response = okHttpClient.newCall(request).execute();

            if (response.isSuccessful()) {
                NewsItem item = gson.fromJson(response.body().string(), NewsItem.class);
                if (item != null) {
                    newsList.add(item);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executorService != null && !executorService.isShutdown()) {
            executorService.shutdown();
        }
    }
}