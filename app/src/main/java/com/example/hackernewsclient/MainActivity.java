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

    // 安全 Handler（无内存泄漏）
    private static class MyHandler extends Handler {
        private final WeakReference<MainActivity> ref;
        public MyHandler(MainActivity activity) {
            super(Looper.getMainLooper());
            ref = new WeakReference<>(activity);
        }

        @Override
        public void handleMessage(@NonNull Message msg) {
            MainActivity act = ref.get();
            if (act == null) return;

            act.isLoading = false;
            switch (msg.what) {
                case MSG_LOADING:
                    act.tvStatus.setText("状态：正在请求新闻数据...");
                    break;

                case MSG_FIRST_SUCCESS:
                    List<NewsItem> firstList = (List<NewsItem>) msg.obj;
                    act.newsAdapter.setNewsList(firstList);
                    act.tvStatus.setText("状态：首次加载完成 → " + firstList.size() + " 条新闻");
                    act.hasMore = true;
                    break;

                case MSG_LOAD_MORE_SUCCESS:
                    List<NewsItem> moreList = (List<NewsItem>) msg.obj;
                    act.newsAdapter.addNewsList(moreList);
                    int total = act.newsAdapter.getItemCount();
                    act.tvStatus.setText("状态：加载更多完成 → 共 " + total + " 条新闻");

                    if (total >= act.totalNewsIdList.size()) {
                        act.hasMore = false;
                        act.tvStatus.setText("状态：已加载全部新闻 ✅");
                    }
                    break;

                case MSG_ERROR:
                    act.tvStatus.setText("状态：加载失败 → " + msg.obj);
                    break;
            }
        }
    }

    private MyHandler handler;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        okHttpClient = new OkHttpClient();
        gson = new Gson();
        executorService = Executors.newFixedThreadPool(2);
        handler = new MyHandler(this);

        initView();
        initRecyclerView();
    }

    private void initView() {
        btnLoadNews = findViewById(R.id.btn_load_news);
        tvStatus = findViewById(R.id.tv_status);
        recyclerView = findViewById(R.id.recycler_view);

        btnLoadNews.setOnClickListener(v -> startLoad());
    }

    private void initRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        newsAdapter = new NewsAdapter(new ArrayList<>());
        recyclerView.setAdapter(newsAdapter);
    }

    // 开始加载
    private void startLoad() {
        if (isLoading) return;
        isLoading = true;
        currentPage = 0;
        hasMore = true;
        handler.sendEmptyMessage(MSG_LOADING);

        executorService.execute(() -> {
            try {
                String url = "https://hacker-news.firebaseio.com/v0/topstories.json";
                Response response = okHttpClient.newCall(new Request.Builder().url(url).build()).execute();

                if (!response.isSuccessful()) throw new Exception("服务器错误：" + response.code());
                if (response.body() == null) throw new Exception("响应数据为空");

                Type type = new TypeToken<List<Integer>>() {}.getType();
                totalNewsIdList = gson.fromJson(response.body().string(), type);
                loadPage(0);

            } catch (Exception e) {
                sendError(e.getMessage());
            }
        });
    }

    // 分页加载
    private void loadPage(int page) {
        executorService.execute(() -> {
            try {
                int from = page * PAGE_COUNT;
                int to = Math.min(from + PAGE_COUNT, totalNewsIdList.size());

                if (from >= to) {
                    hasMore = false;
                    sendError("已全部加载");
                    return;
                }

                List<Integer> ids = totalNewsIdList.subList(from, to);
                List<NewsItem> list = new ArrayList<>();

                for (int id : ids) {
                    String itemUrl = "https://hacker-news.firebaseio.com/v0/item/" + id + ".json";
                    Response res = okHttpClient.newCall(new Request.Builder().url(itemUrl).build()).execute();

                    if (res.isSuccessful() && res.body() != null) {
                        NewsItem item = gson.fromJson(res.body().string(), NewsItem.class);
                        if (item != null) list.add(item);
                    }
                }

                Message msg = Message.obtain();
                msg.what = page == 0 ? MSG_FIRST_SUCCESS : MSG_LOAD_MORE_SUCCESS;
                msg.obj = list;
                handler.sendMessage(msg);

            } catch (Exception e) {
                sendError(e.getMessage());
            }
        });
    }

    private void sendError(String msg) {
        Message message = Message.obtain();
        message.what = MSG_ERROR;
        message.obj = msg;
        handler.sendMessage(message);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executorService != null) executorService.shutdown();
    }
}