package com.umrefill.app.ui.admin;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;

import com.umrefill.app.R;
import com.umrefill.app.ai.FaultFlagger;
import com.umrefill.app.data.ServiceLocator;
import com.umrefill.app.data.entity.Faculty;
import com.umrefill.app.data.entity.Floor;
import com.umrefill.app.data.entity.RefillPoint;
import com.umrefill.app.data.entity.Report;
import com.umrefill.app.data.repo.RefillPointRepository;
import com.umrefill.app.data.repo.ReportRepository;
import com.umrefill.app.util.AppExecutors;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * FR5.3: Builds and shares a CSV export of all refill points and their open fault reports.
 */
public final class CsvExporter {

    private static final String EXPORT_DIR = "exports";
    private static final String EXPORT_FILENAME = "umrefill_points_faults.csv";
    private static final byte[] UTF8_BOM = new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};

    private CsvExporter() {}

    /**
     * Generates the CSV file in app cache and opens the Android share sheet.
     */
    public static void exportAndShare(@NonNull Context context) {
        final Context appContext = context.getApplicationContext();
        AppExecutors.io().execute(() -> {
            try {
                String csv = buildPointsAndFaultsCsv(
                        ServiceLocator.refillPoints(),
                        ServiceLocator.reports(),
                        System.currentTimeMillis());

                File dir = new File(appContext.getCacheDir(), EXPORT_DIR);
                if (!dir.exists() && !dir.mkdirs()) {
                    throw new IOException("Could not create export directory");
                }
                File outFile = new File(dir, EXPORT_FILENAME);
                try (FileOutputStream fos = new FileOutputStream(outFile)) {
                    fos.write(UTF8_BOM);
                    fos.write(csv.getBytes(StandardCharsets.UTF_8));
                }

                Uri uri = FileProvider.getUriForFile(
                        appContext,
                        appContext.getPackageName() + ".fileprovider",
                        outFile);

                AppExecutors.main().execute(() -> launchShareChooser(context, uri));
            } catch (IOException e) {
                AppExecutors.main().execute(() ->
                        Toast.makeText(appContext, R.string.msg_csv_export_failed, Toast.LENGTH_SHORT).show());
            }
        });
    }

    private static void launchShareChooser(@NonNull Context context, @NonNull Uri uri) {
        Intent share = new Intent(Intent.ACTION_SEND);
        share.setType("text/csv");
        share.putExtra(Intent.EXTRA_STREAM, uri);
        share.putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.csv_share_subject));
        share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        try {
            context.startActivity(Intent.createChooser(share, context.getString(R.string.csv_share_title)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(context, R.string.msg_no_share_app, Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Builds an RFC 4180 CSV string with a header row listing all points and their open faults.
     */
    @NonNull
    public static String buildPointsAndFaultsCsv(@NonNull RefillPointRepository pointRepo,
                                                 @NonNull ReportRepository reportRepo,
                                                 long now) {
        Map<Long, List<Report>> openByPoint = new HashMap<>();
        for (Report report : reportRepo.getOpenReports()) {
            openByPoint.computeIfAbsent(report.pointId, k -> new ArrayList<>()).add(report);
        }

        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
        StringBuilder sb = new StringBuilder();
        sb.append("Point ID,Faculty,Floor,Name,Type,Status,Accessible,QR Code,X %,Y %,Location Note,Last Confirmed,Open Fault Count,Likely Faulty,Open Fault Details\r\n");

        for (Faculty faculty : pointRepo.getFaculties()) {
            for (Floor floor : pointRepo.getFloors(faculty.facultyId)) {
                for (RefillPoint point : pointRepo.getPoints(floor.floorId)) {
                    List<Report> allForPoint = reportRepo.getReportsForPoint(point.pointId);
                    boolean likelyFaulty = FaultFlagger.isLikelyFaulty(allForPoint, now);
                    List<Report> openForPoint = openByPoint.get(point.pointId);
                    int openCount = openForPoint == null ? 0 : openForPoint.size();

                    String openDetails = formatOpenFaultDetails(openForPoint);
                    String lastConfirmed = point.lastConfirmedAt > 0
                            ? dateFormat.format(new Date(point.lastConfirmedAt))
                            : "";

                    sb.append(point.pointId).append(',')
                            .append(escapeCsv(faculty.shortCode)).append(',')
                            .append(escapeCsv(floor.fullLabel())).append(',')
                            .append(escapeCsv(point.name)).append(',')
                            .append(escapeCsv(point.type)).append(',')
                            .append(escapeCsv(point.status)).append(',')
                            .append(point.accessible ? "Yes" : "No").append(',')
                            .append(escapeCsv(point.qrCode)).append(',')
                            .append(String.format(Locale.US, "%.2f", point.xPct)).append(',')
                            .append(String.format(Locale.US, "%.2f", point.yPct)).append(',')
                            .append(escapeCsv(point.locationNote)).append(',')
                            .append(escapeCsv(lastConfirmed)).append(',')
                            .append(openCount).append(',')
                            .append(likelyFaulty ? "Yes" : "No").append(',')
                            .append(escapeCsv(openDetails))
                            .append("\r\n");
                }
            }
        }
        return sb.toString();
    }

    private static String formatOpenFaultDetails(@Nullable List<Report> openReports) {
        if (openReports == null || openReports.isEmpty()) {
            return "";
        }
        StringBuilder details = new StringBuilder();
        for (int i = 0; i < openReports.size(); i++) {
            Report r = openReports.get(i);
            if (i > 0) {
                details.append("; ");
            }
            details.append('[').append(r.status).append(']');
            if (r.note != null && !r.note.trim().isEmpty()) {
                details.append(' ').append(r.note.trim());
            }
        }
        return details.toString();
    }

    /**
     * Escapes a cell value per RFC 4180 so the CSV opens cleanly in Excel.
     */
    @NonNull
    public static String escapeCsv(@Nullable String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.contains(",") || value.contains("\"")
                || value.contains("\n") || value.contains("\r");
        if (!needsQuotes) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
