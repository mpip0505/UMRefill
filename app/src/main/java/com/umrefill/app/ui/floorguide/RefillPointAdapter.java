package com.umrefill.app.ui.floorguide;

import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.umrefill.app.R;
import com.umrefill.app.data.entity.PointType;
import com.umrefill.app.data.entity.RefillPoint;
import com.umrefill.app.util.StatusUtils;

import java.util.ArrayList;
import java.util.List;

public class RefillPointAdapter extends RecyclerView.Adapter<RefillPointAdapter.ViewHolder> {

    public interface OnPointClickListener {
        void onPointClick(RefillPoint point);
    }

    private final List<RefillPoint> points = new ArrayList<>();
    private final OnPointClickListener listener;

    public RefillPointAdapter(OnPointClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<RefillPoint> newPoints) {
        points.clear();
        if (newPoints != null) {
            points.addAll(newPoints);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_refill_point, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        RefillPoint point = points.get(position);
        Context context = holder.itemView.getContext();

        holder.txtPointName.setText(point.name);

        // Location Note
        if (!TextUtils.isEmpty(point.locationNote)) {
            holder.txtLocationNote.setText(point.locationNote);
            holder.txtLocationNote.setVisibility(View.VISIBLE);
        } else {
            holder.txtLocationNote.setVisibility(View.GONE);
        }

        // Type label (localized)
        String typeLabel = getTypeLabel(context, point.type);
        if (point.accessible) {
            typeLabel = typeLabel + " • " + context.getString(R.string.accessible_badge);
        }
        holder.txtPointType.setText(typeLabel);

        // Status badge (Icon + Word + Colour)
        StatusUtils.bindStatusBadge(context, holder.layoutStatusBadge, holder.imgStatusIcon, holder.txtStatusWord, point.status);

        // Click listener
        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION && listener != null) {
                listener.onPointClick(points.get(pos));
            }
        });
    }

    @Override
    public int getItemCount() {
        return points.size();
    }

    private String getTypeLabel(Context context, String type) {
        if (type == null) return "";
        switch (type) {
            case PointType.COLD:
                return context.getString(R.string.filter_type_cold);
            case PointType.FILTERED:
                return context.getString(R.string.filter_type_filtered);
            case PointType.NORMAL:
                return context.getString(R.string.filter_type_normal);
            default:
                return type;
        }
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView txtPointName;
        final TextView txtPointType;
        final TextView txtLocationNote;
        final View layoutStatusBadge;
        final ImageView imgStatusIcon;
        final TextView txtStatusWord;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            txtPointName = itemView.findViewById(R.id.txtPointName);
            txtPointType = itemView.findViewById(R.id.txtPointType);
            txtLocationNote = itemView.findViewById(R.id.txtLocationNote);
            layoutStatusBadge = itemView.findViewById(R.id.layoutStatusBadge);
            imgStatusIcon = itemView.findViewById(R.id.imgStatusIcon);
            txtStatusWord = itemView.findViewById(R.id.txtStatusWord);
        }
    }
}
