package com.jgc.app.ui;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import com.jgc.app.R;
import com.jgc.app.model.LedgerRecord;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class LedgerRecordAdapter extends BaseAdapter {
    private final LayoutInflater inflater;
    private final List<LedgerRecord> records = new ArrayList<>();

    public LedgerRecordAdapter(Context context) {
        inflater = LayoutInflater.from(context);
    }

    public void setRecords(List<LedgerRecord> data) {
        records.clear();
        if (data != null) {
            records.addAll(data);
        }
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return records.size();
    }

    @Override
    public LedgerRecord getItem(int position) {
        return records.get(position);
    }

    @Override
    public long getItemId(int position) {
        return records.get(position).getId();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.row_record, parent, false);
            holder = new ViewHolder(convertView);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        LedgerRecord record = getItem(position);
        holder.title.setText(record.getTitle());
        holder.meta.setText(record.getCategoryName() + " · " + record.getRecordDate());
        String memo = record.getMemo();
        if (memo == null || memo.trim().isEmpty()) {
            holder.memo.setVisibility(View.GONE);
        } else {
            holder.memo.setVisibility(View.VISIBLE);
            holder.memo.setText(memo);
        }

        int amountColor = record.isIncome() ? Color.parseColor("#2E8B57") : Color.parseColor("#C94C4C");
        String prefix = record.isIncome() ? "+ " : "- ";
        holder.amount.setText(prefix + String.format(Locale.CHINA, "¥%.2f", record.getAmount()));
        holder.amount.setTextColor(amountColor);
        holder.color.setBackgroundColor(parseColor(record.getCategoryColor()));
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
        final TextView title;
        final TextView meta;
        final TextView memo;
        final TextView amount;

        ViewHolder(View view) {
            color = view.findViewById(R.id.viewRecordColor);
            title = view.findViewById(R.id.tvRecordTitle);
            meta = view.findViewById(R.id.tvRecordMeta);
            memo = view.findViewById(R.id.tvRecordMemo);
            amount = view.findViewById(R.id.tvRecordAmount);
        }
    }
}

