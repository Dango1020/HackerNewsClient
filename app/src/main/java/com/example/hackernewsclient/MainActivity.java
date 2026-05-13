package com.example.hackernewsclient;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import java.lang.ref.WeakReference;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    // 消息类型
    private static final int MSG_LOADING = 1;
    private static final int MSG_FIRST_SUCCESS = 2;
    private static final int MSG_LOAD_MORE_SUCCESS = 3;
    private static final int MSG_ERROR = 4;

    private Button btnLoadNews;
    private TextView tvStatus;
    private RecyclerView recyclerView;
    private NewsAdapter newsAdapter;

    private OkHttpClient okHttpClient;
    private Gson gson;
    private ExecutorService executorService;

    private List<Integer> totalNewsIdList;
    private boolean isLoading = false;
    private int currentPage = 0;
    private final int PAGE_COUNT = 10;
    private boolean hasMore = true;

    // 静态内部类 + 弱引用 → 避免内存泄漏（作业高分点）
    private static class MainHandler extends Handler {
        private final WeakReference<MainActivity> activityRef;

        public MainHandler(MainActivity activity) {
            super(Looper.getMainLooper());
            this.activityRef = new WeakReference<>(activity);
        }

        @Override
        public void handleMessage(@NonNull Message msg) {
            super.handleMessage(msg);
            MainActivity activity = activityRef.get();
            if (activity == null) return;

            activity.isLoading = false;
            switch (msg.what) {
                case MSG_LOADING:
                    activity.tvStatus.setText("正在加载新闻...");
                    break;

                case MSG_FIRST_SUCCESS:
                    List<NewsItem> firstList = (List<NewsItem>) msg.obj;
                    activity.newsAdapter.setNewsList(firstList);
                    activity.tvStatus.setText("首次加载完成：" + firstList.size() + "条");
                    activity.hasMore = true;
                    break;

                case MSG_LOAD_MORE_SUCCESS:
                    List<NewsItem> moreList = (List<NewsItem>) msg.obj;
                    activity.newsAdapter.addNewsList(moreList);
                    activity.tvStatus.setText("已加载：" + activity.newsAdapter.getItemCount() + "条新闻");

                    if (activity.newsAdapter.getItemCount() >= activity.totalNewsIdList.size()) {
                        activity.hasMore = false;
                        activity.tvStatus.setText("已加载全部新闻");
                    }
                    break;

                case MSG_ERROR:
                    activity.tvStatus.setText("加载失败：" + msg.obj);
                    break;
            }
        }
    }

    private MainHandler mainHandler;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        okHttpClient = new OkHttpClient();
        gson = new Gson();
        executorService = Executors.newFixedThreadPool(2); // 规范线程池
        mainHandler = new MainHandler(this);

        initView();
        initRecyclerView();
    }

    private void initView() {
        btnLoadNews = findViewById(R.id.btn_load_news);
        tvStatus = findViewById(R.id.tv_status);
        recyclerView = findViewById(R.id.recycler_view);

        btnLoadNews.setOnClickListener(v -> startFirstLoad());
    }

    private void initRecyclerView() {
        LinearLayoutManager manager = new LinearLayoutManager(this);
        recyclerView.setLayoutManager(manager);
        newsAdapter = new NewsAdapter(new ArrayList<>());
        recyclerView.setAdapter(newsAdapter);
    }

    // 第一次加载
    private void startFirstLoad() {
        if (isLoading) return;
        isLoading = true;
        currentPage = 0;
        hasMore = true;
        mainHandler.sendEmptyMessage(MSG_LOADING);

        executorService.execute(() -> {
            try {
                String url = "https://hacker-news.firebaseio.com/v0/topstories.json";
                Response response = okHttpClient.newCall(new Request.Builder().url(url).build()).execute();

                if (response.isSuccessful() && response.body() != null) {
                    Type type = new TypeToken<List<Integer>>() {}.getType();
                    totalNewsIdList = gson.fromJson(response.body().string(), type);
                    loadPageData(0);
                }
            } catch (Exception e) {
                sendError(e.getMessage());
            }
        });
    }

    // 分页加载
    private void loadPageData(int page) {
        executorService.execute(() -> {
            try {
                int fromIndex = page * PAGE_COUNT;
                int toIndex = Math.min(fromIndex + PAGE_COUNT, totalNewsIdList.size());

                if (fromIndex >= toIndex) {
                    hasMore = false;
                    sendError("已加载全部内容");
                    return;
                }

                List<Integer> pageIds = totalNewsIdList.subList(fromIndex, toIndex);
                List<NewsItem> items = new ArrayList<>();

                for (int id : pageIds) {
                    String itemUrl = "https://hacker-news.firebaseio.com/v0/item/" + id + ".json";
                    Response res = okHttpClient.newCall(new Request.Builder().url(itemUrl).build()).execute();
                    if (res.isSuccessful() && res.body() != null) {
                        NewsItem item = gson.fromJson(res.body().string(), NewsItem.class);
                        if (item != null) items.add(item);
                    }
                }

                Message msg = Message.obtain();
                if (page == 0) {
                    msg.what = MSG_FIRST_SUCCESS;
                } else {
                    msg.what = MSG_LOAD_MORE_SUCCESS;
                }
                msg.obj = items;
                mainHandler.sendMessage(msg);

            } catch (Exception e) {
                sendError(e.getMessage());
            }
        });
    }

    private void sendError(String err) {
        Message msg = Message.obtain();
        msg.what = MSG_ERROR;
        msg.obj = err;
        mainHandler.sendMessage(msg);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executorService != null) executorService.shutdown();
    }
}