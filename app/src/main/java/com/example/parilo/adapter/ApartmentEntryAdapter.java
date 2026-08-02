package com.example.parilo.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.parilo.R;
import com.example.parilo.model.ApartmentEntry;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ApartmentEntryAdapter extends RecyclerView.Adapter<ApartmentEntryAdapter.ViewHolder> {

    public interface OnEntryDeleteListener {
        void onDelete(ApartmentEntry entry);
    }

    private final List<ApartmentEntry> entries = new ArrayList<>();
    private OnEntryDeleteListener deleteListener;

    public void setEntries(List<ApartmentEntry> newEntries) {
        entries.clear();
        if (newEntries != null) {
            entries.addAll(newEntries);
        }
        notifyDataSetChanged();
    }

    public void setOnEntryDeleteListener(OnEntryDeleteListener listener) {
        this.deleteListener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_apartment_entry, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ApartmentEntry entry = entries.get(position);
        holder.tvApartmentName.setText(entry.getApartmentName());

        String hoursText = formatHours(entry.getHoursSpent());
        if (entry.getStartTime() != null && entry.getEndTime() != null) {
            holder.tvHours.setText(holder.itemView.getContext().getString(
                    R.string.entry_time_range,
                    entry.getStartTime(),
                    entry.getEndTime(),
                    hoursText
            ));
        } else {
            holder.tvHours.setText(holder.itemView.getContext().getString(
                    R.string.hours_format,
                    hoursText
            ));
        }

        holder.btnDelete.setOnClickListener(v -> {
            if (deleteListener != null) {
                deleteListener.onDelete(entry);
            }
        });
    }

    @Override
    public int getItemCount() {
        return entries.size();
    }

    private static String formatHours(double hours) {
        if (hours == (long) hours) {
            return String.format(Locale.getDefault(), "%d", (long) hours);
        }
        return String.format(Locale.getDefault(), "%.1f", hours);
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvApartmentName;
        final TextView tvHours;
        final ImageButton btnDelete;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvApartmentName = itemView.findViewById(R.id.tv_apartment_name);
            tvHours = itemView.findViewById(R.id.tv_hours);
            btnDelete = itemView.findViewById(R.id.btn_delete);
        }
    }
}
