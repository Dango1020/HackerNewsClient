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
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "News_Demo";

    // 消息类型
    private static final int MSG_LOADING = 1;
    private static final int MSG_FIRST_SUCCESS = 2;
    private static final int MSG_LOAD_MORE_SUCCESS = 3;
    private static final int MSG_ERROR = 4;

    private Button btnLoadNews;
    private Button btnClear;
    private TextView tvStatus;
    private RecyclerView recyclerView;
    private NewsAdapter newsAdapter;

    private OkHttpClient okHttpClient;
    private Gson gson;
    private ExecutorService executorService;

    // ====================== 懒加载核心变量 ======================
    private List<Integer> totalNewsIdList;
    private boolean isLoading = false;
    private int currentPage = 0;
    private final int PAGE_COUNT = 20;

    // 🔥 关键修复：增加“是否还有更多数据”
    private boolean hasMore = true;

    // ====================== Handler ======================
    private final Handler mainHandler = new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(@NonNull Message msg) {
            isLoading = false;

            switch (msg.what) {
                case MSG_LOADING:
                    tvStatus.setText("正在加载新闻...");
                    break;

                case MSG_FIRST_SUCCESS:
                    List<NewsItem> firstList = (List<NewsItem>) msg.obj;
                    newsAdapter.setNewsList(firstList);
                    tvStatus.setText("首次加载完成：" + firstList.size() + "条");
                    hasMore = true; // 重置
                    break;

                case MSG_LOAD_MORE_SUCCESS:
                    List<NewsItem> moreList = (List<NewsItem>) msg.obj;
                    newsAdapter.addNewsList(moreList);
                    tvStatus.setText("加载更多完成，总共：" + newsAdapter.getItemCount() + "条");

                    // 🔥 关键修复：判断是否还有更多数据
                    if (newsAdapter.getItemCount() >= totalNewsIdList.size()) {
                        hasMore = false;
                        tvStatus.setText("已加载全部新闻");
                    }
                    break;

                case MSG_ERROR:
                    tvStatus.setText("加载失败：" + msg.obj);
                    break;
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        okHttpClient = new OkHttpClient();
        gson = new Gson();
        executorService = Executors.newFixedThreadPool(3);

        initView();
        initRecyclerView();
    }

    private void initView() {
        btnLoadNews = findViewById(R.id.btn_load_news);
        btnClear = findViewById(R.id.btn_clear);
        tvStatus = findViewById(R.id.tv_status);
        recyclerView = findViewById(R.id.recycler_view);

        btnLoadNews.setOnClickListener(v -> startFirstLoad());

        btnClear.setOnClickListener(v -> {
            tvStatus.setText("点击上方按钮开始演示异步请求流程");
            newsAdapter.setNewsList(new ArrayList<>());
            currentPage = 0;
            totalNewsIdList = null;
            hasMore = true;
        });
    }

    private void initRecyclerView() {
        LinearLayoutManager manager = new LinearLayoutManager(this);
        recyclerView.setLayoutManager(manager);
        newsAdapter = new NewsAdapter(new ArrayList<>());
        recyclerView.setAdapter(newsAdapter);

        // ====================== 修复后的滑动监听 ======================
        recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);

                // 🔥 关键修复：没有更多数据 → 直接 return，不再加载
                if (dy <= 0 || isLoading || !hasMore || totalNewsIdList == null) {
                    return;
                }

                LinearLayoutManager lm = (LinearLayoutManager) recyclerView.getLayoutManager();
                int last = lm.findLastVisibleItemPosition();
                int total = newsAdapter.getItemCount();

                if (last >= total - 2) {
                    loadMoreData();
                }
            }
        });
    }

    // ====================== 第一次加载 ======================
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

    // ====================== 加载更多 ======================
    private void loadMoreData() {
        if (isLoading || !hasMore) return; // 🔥 加了防重复
        isLoading = true;
        currentPage++;
        loadPageData(currentPage);
    }

    // ====================== 加载一页 ======================
    private void loadPageData(int page) {
        executorService.execute(() -> {
            try {
                int fromIndex = page * PAGE_COUNT;
                int toIndex = Math.min(fromIndex + PAGE_COUNT, totalNewsIdList.size());

                // 🔥 关键修复：没有数据了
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
                        items.add(gson.fromJson(res.body().string(), NewsItem.class));
                    }
                }

                if (page == 0) {
                    Message msg = Message.obtain();
                    msg.what = MSG_FIRST_SUCCESS;
                    msg.obj = items;
                    mainHandler.sendMessage(msg);
                } else {
                    Message msg = Message.obtain();
                    msg.what = MSG_LOAD_MORE_SUCCESS;
                    msg.obj = items;
                    mainHandler.sendMessage(msg);
                }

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
        executorService.shutdown();
    }
}