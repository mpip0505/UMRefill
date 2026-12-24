package com.umrefill.app.ui.common;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.umrefill.app.R;
import com.umrefill.app.data.entity.PointStatus;
import com.umrefill.app.data.entity.RefillPoint;

import java.util.ArrayList;
import java.util.List;

/**
 * Cards for a faculty or a floor (FR2.1): icon or level, name, and how many of its water points
 * work. Rows can be split into groups with a header, e.g. "Block A".
 */
public class PlaceAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int TYPE_HEADER = 0;
    private static final int TYPE_PLACE = 1;

    public interface OnPlaceClickListener {
        /** @param id the facultyId or floorId given to {@link Row#place} */
        void onPlaceClick(long id);
    }

    /** One header or one card. */
    public static final class Row {
        final boolean header;
        final long id;
        @Nullable final String lead;
        @NonNull final String title;
        @Nullable final String subtitle;
        @NonNull final String spokenTitle;
        final int working;
        final int total;

        private Row(boolean header, long id, @Nullable String lead, @NonNull String title,
                    @Nullable String subtitle, @NonNull String spokenTitle, int working, int total) {
            this.header = header;
            this.id = id;
            this.lead = lead;
            this.title = title;
            this.subtitle = subtitle;
            this.spokenTitle = spokenTitle;
            this.working = working;
            this.total = total;
        }

        @NonNull
        public static Row header(@NonNull String title) {
            return new Row(true, RecyclerView.NO_ID, null, title, null, title, 0, 0);
        }

        /**
         * @param lead        short text for the circle (a level such as "G"), or null for the building icon
         * @param spokenTitle full name for screen readers, e.g. "Block A · Ground Floor"
         */
        @NonNull
        public static Row place(long id, @Nullable String lead, @NonNull String title,
                                @Nullable String subtitle, @NonNull String spokenTitle,
                                @NonNull List<RefillPoint> points) {
            int working = 0;
            for (RefillPoint p : points) {
                if (PointStatus.WORKING.equals(p.status)) working++;
            }
            return new Row(false, id, lead, title, subtitle, spokenTitle, working, points.size());
        }
    }

    private final List<Row> rows = new ArrayList<>();
    private final OnPlaceClickListener listener;

    public PlaceAdapter(@NonNull OnPlaceClickListener listener) {
        this.listener = listener;
    }

    public void submit(@NonNull List<Row> newRows) {
        rows.clear();
        rows.addAll(newRows);
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return rows.get(position).header ? TYPE_HEADER : TYPE_PLACE;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_HEADER) {
            return new RecyclerView.ViewHolder(
                    inflater.inflate(R.layout.item_place_header, parent, false)) { };
        }
        return new PlaceHolder(inflater.inflate(R.layout.item_place, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Row row = rows.get(position);
        if (row.header) {
            ((TextView) holder.itemView).setText(row.title);
            return;
        }
        ((PlaceHolder) holder).bind(row);
        holder.itemView.setOnClickListener(v -> listener.onPlaceClick(row.id));
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    private static final class PlaceHolder extends RecyclerView.ViewHolder {
        private static final float NO_WATER_ALPHA = 0.5f;

        final View leadCircle;
        final View imgLead;
        final TextView txtLead;
        final TextView txtTitle;
        final TextView txtSubtitle;
        final TextView txtBadge;

        PlaceHolder(@NonNull View itemView) {
            super(itemView);
            leadCircle = itemView.findViewById(R.id.leadCircle);
            imgLead = itemView.findViewById(R.id.imgLead);
            txtLead = itemView.findViewById(R.id.txtLead);
            txtTitle = itemView.findViewById(R.id.txtTitle);
            txtSubtitle = itemView.findViewById(R.id.txtSubtitle);
            txtBadge = itemView.findViewById(R.id.txtBadge);
        }

        void bind(@NonNull Row row) {
            Context context = itemView.getContext();
            imgLead.setVisibility(row.lead == null ? View.VISIBLE : View.GONE);
            txtLead.setText(row.lead);
            txtTitle.setText(row.title);

            boolean hasPoints = row.total > 0;
            // Greyed out, but still opens: the floor plan can guide people to another floor.
            leadCircle.setAlpha(hasPoints ? 1f : NO_WATER_ALPHA);

            String availability = hasPoints
                    ? context.getString(R.string.points_working_format, row.working, row.total)
                    : context.getString(R.string.points_none);
            String subtitle = row.subtitle != null ? row.subtitle : hasPoints ? null : availability;
            txtSubtitle.setText(subtitle);
            txtSubtitle.setVisibility(subtitle == null ? View.GONE : View.VISIBLE);

            txtBadge.setVisibility(hasPoints ? View.VISIBLE : View.GONE);
            if (hasPoints) {
                StatusStyle.applyBadge(txtBadge,
                        row.working > 0 ? PointStatus.WORKING : PointStatus.BROKEN);
                txtBadge.setText(availability);
            }
            itemView.setContentDescription(row.spokenTitle + ". " + availability);
        }
    }
}
