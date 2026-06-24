package com.jgc.app.ui;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import com.jgc.app.R;
import com.jgc.app.model.Category;

import java.util.ArrayList;
import java.util.List;

public class CategoryAdapter extends BaseAdapter {
    private final LayoutInflater inflater;
    private final List<Category> categories = new ArrayList<>();

    public CategoryAdapter(Context context) {
        inflater = LayoutInflater.from(context);
    }

    public void setCategories(List<Category> data) {
        categories.clear();
        if (data != null) {
            categories.addAll(data);
        }
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return categories.size();
    }

    @Override
    public Category getItem(int position) {
        return categories.get(position);
    }

    @Override
    public long getItemId(int position) {
        return categories.get(position).getId();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.row_category, parent, false);
            holder = new ViewHolder(convertView);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Category category = getItem(position);
        holder.name.setText(category.getName());
        holder.type.setText(category.getTypeLabel());
        holder.defaultTag.setVisibility(category.isDefaultCategory() ? View.VISIBLE : View.INVISIBLE);
        holder.color.setBackgroundColor(parseColor(category.getColor()));
        return convertView;
    }

    private int parseColor(String color) {
        try {
            return Color.parseColor(color);
        } catch (IllegalArgumentException e) {
            return Color.parseColor("#1D6F73");
        }
    }

    private static class ViewHolder {
        final View color;
        final TextView name;
        final TextView type;
        final TextView defaultTag;

        ViewHolder(View view) {
            color = view.findViewById(R.id.viewCategoryColor);
            name = view.findViewById(R.id.tvCategoryName);
            type = view.findViewById(R.id.tvCategoryType);
            defaultTag = view.findViewById(R.id.tvCategoryDefault);
        }
    }
}

