package com.example.hackernewsclient;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import java.util.List;

/**
 * RecyclerView 适配器
 * 负责将 NewsItem 数据绑定到列表项视图
 */
public class NewsAdapter extends RecyclerView.Adapter<NewsAdapter.NewsViewHolder> {

    private List<NewsItem> newsList;  // 新闻数据列表

    /**
     * 构造函数
     */
    public NewsAdapter(List<NewsItem> newsList) {
        this.newsList = newsList;
    }

    /**
     * 更新数据（刷新用）
     */
    public void setNewsList(List<NewsItem> newsList) {
        this.newsList = newsList;
        notifyDataSetChanged();  // 通知列表数据已更新
    }

    // ======================
    // 懒加载专用：只保留这一个！
    // ======================
    public void addNewsList(List<NewsItem> newList) {
        int start = newsList.size();
        newsList.addAll(newList);
        notifyItemRangeInserted(start, newList.size());
    }

    /**
     * 创建 ViewHolder
     */
    @NonNull
    @Override
    public NewsViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // 加载列表项布局
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_news, parent, false);
        return new NewsViewHolder(view);
    }

    /**
     * 绑定数据到 ViewHolder
     */
    @Override
    public void onBindViewHolder(@NonNull NewsViewHolder holder, int position) {
        NewsItem newsItem = newsList.get(position);

        // 绑定数据到视图
        holder.tvTitle.setText(newsItem.getTitle());
        holder.tvAuthor.setText("作者：" + newsItem.getBy());
        holder.tvScore.setText("分数：" + newsItem.getScore());
        holder.tvTime.setText(newsItem.getFormattedTime());

        // 使用 Glide 加载图片
        Glide.with(holder.itemView.getContext())
                .load(R.drawable.ic_news_placeholder)
                .placeholder(R.drawable.ic_loading)
                .error(R.drawable.ic_error)
                .into(holder.ivThumbnail);

        // 如果有原文链接，显示链接图标
        if (newsItem.getUrl() != null && !newsItem.getUrl().isEmpty()) {
            holder.ivLink.setVisibility(View.VISIBLE);
        } else {
            holder.ivLink.setVisibility(View.GONE);
        }
    }

    /**
     * 获取数据项数量
     */
    @Override
    public int getItemCount() {
        return newsList == null ? 0 : newsList.size();
    }

    /**
     * ViewHolder 内部类
     */
    static class NewsViewHolder extends RecyclerView.ViewHolder {
        ImageView ivThumbnail;
        TextView tvTitle;
        TextView tvAuthor;
        TextView tvScore;
        TextView tvTime;
        ImageView ivLink;

        public NewsViewHolder(@NonNull View itemView) {
            super(itemView);

            ivThumbnail = itemView.findViewById(R.id.iv_thumbnail);
            tvTitle = itemView.findViewById(R.id.tv_title);
            tvAuthor = itemView.findViewById(R.id.tv_author);
            tvScore = itemView.findViewById(R.id.tv_score);
            tvTime = itemView.findViewById(R.id.tv_time);
            ivLink = itemView.findViewById(R.id.iv_link);
        }
    }
}