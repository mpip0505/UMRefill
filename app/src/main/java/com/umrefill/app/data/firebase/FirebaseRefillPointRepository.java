package com.umrefill.app.data.firebase;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.Source;
import com.google.firebase.firestore.WriteBatch;
import com.umrefill.app.data.entity.EntryPoint;
import com.umrefill.app.data.entity.Faculty;
import com.umrefill.app.data.entity.Floor;
import com.umrefill.app.data.entity.RefillPoint;
import com.umrefill.app.data.fake.FakeRefillPointRepository;
import com.umrefill.app.data.repo.DataException;
import com.umrefill.app.data.repo.RefillPointRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;

/**
 * Refill points shared by all phones. Faculties, floors and entry points still come from the code,
 * because they belong to the map images inside the app.
 *
 * Reads are instant and safe on the main thread: Firestore pushes every change into
 * {@link #points}, and screens read that list. Until the first push arrives (first start, no
 * connection) the list holds the points seeded in code. Writes wait for the server.
 */
public class FirebaseRefillPointRepository implements RefillPointRepository {
    private static final String TAG = "UMRefill-Firebase";

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final FakeRefillPointRepository local = new FakeRefillPointRepository();
    private final List<RefillPoint> seed;

    /** Replaced as a whole on every change, never edited, so any thread can read it. */
    @NonNull
    private volatile List<RefillPoint> points;
    private final List<Runnable> listeners = new CopyOnWriteArrayList<>();

    public FirebaseRefillPointRepository() {
        List<RefillPoint> all = new ArrayList<>();
        for (Faculty faculty : local.getFaculties()) {
            for (Floor floor : local.getFloors(faculty.facultyId)) {
                all.addAll(local.getPoints(floor.floorId));
            }
        }
        seed = Collections.unmodifiableList(all);
        points = seed;
        // Its own thread, so the list is updated even while the main thread is busy.
        collection().addSnapshotListener(Executors.newSingleThreadExecutor(), this::onPointsChanged);
    }

    private CollectionReference collection() {
        return db.collection(FirestoreMapper.POINTS);
    }

    private void onPointsChanged(@Nullable QuerySnapshot snapshot,
                                 @Nullable FirebaseFirestoreException error) {
        if (error != null || snapshot == null) {
            Log.w(TAG, "Refill points are not updating", error);
            return;
        }
        List<RefillPoint> fresh = new ArrayList<>();
        for (DocumentSnapshot doc : snapshot.getDocuments()) {
            RefillPoint p = doc.getData() == null ? null : FirestoreMapper.pointFromMap(doc.getData());
            if (p != null) fresh.add(p);
        }
        // Nothing uploaded yet, or nothing saved on this phone yet: keep the seed.
        if (fresh.isEmpty()) return;
        Collections.sort(fresh, (a, b) -> Long.compare(a.pointId, b.pointId));
        points = Collections.unmodifiableList(fresh);
        for (Runnable listener : listeners) listener.run();
    }

    @Override
    public void addChangeListener(@NonNull Runnable listener) {
        listeners.add(listener);
    }

    @Override
    public void removeChangeListener(@NonNull Runnable listener) {
        listeners.remove(listener);
    }

    /**
     * Uploads the points seeded in code if the database has none. Runs when an admin logs in,
     * because the rules let only admins add points. Does nothing if it fails; the next admin
     * login tries again.
     */
    void uploadSeedIfEmpty() {
        try {
            QuerySnapshot existing = FirebaseWait.forResult(collection().limit(1).get(Source.SERVER));
            if (!existing.isEmpty()) return;
            WriteBatch batch = db.batch();
            for (RefillPoint p : seed) {
                batch.set(collection().document(String.valueOf(p.pointId)), FirestoreMapper.pointToMap(p));
            }
            FirebaseWait.forWrite(batch.commit());
        } catch (DataException e) {
            Log.w(TAG, "Could not upload the first refill points", e);
        }
    }

    @NonNull
    @Override
    public List<Faculty> getFaculties() {
        return local.getFaculties();
    }

    @NonNull
    @Override
    public List<Floor> getFloors(long facultyId) {
        return local.getFloors(facultyId);
    }

    @Nullable
    @Override
    public Floor getFloor(long floorId) {
        return local.getFloor(floorId);
    }

    @NonNull
    @Override
    public List<EntryPoint> getEntryPoints(long floorId) {
        return local.getEntryPoints(floorId);
    }

    @NonNull
    @Override
    public List<RefillPoint> getPoints(long floorId) {
        List<RefillPoint> result = new ArrayList<>();
        for (RefillPoint p : points) {
            if (p.floorId == floorId) result.add(p);
        }
        return result;
    }

    @Nullable
    @Override
    public RefillPoint getPoint(long pointId) {
        for (RefillPoint p : points) {
            if (p.pointId == pointId) return p;
        }
        return null;
    }

    @Nullable
    @Override
    public RefillPoint findByQrCode(@NonNull String qrCode) {
        for (RefillPoint p : points) {
            if (qrCode.equals(p.qrCode)) return p;
        }
        return null;
    }

    @Override
    public void updateStatus(long pointId, @NonNull String status, long confirmedAt) {
        FirebaseWait.forWrite(collection().document(String.valueOf(pointId))
                .update("status", status, "lastConfirmedAt", confirmedAt));
    }

    @Override
    public long addPoint(@NonNull RefillPoint point) {
        point.pointId = FirestoreMapper.newId();
        save(point);
        return point.pointId;
    }

    @Override
    public void updatePoint(@NonNull RefillPoint point) {
        save(point);
    }

    private void save(@NonNull RefillPoint point) {
        FirebaseWait.forWrite(collection().document(String.valueOf(point.pointId))
                .set(FirestoreMapper.pointToMap(point)));
    }

    @Override
    public void deletePoint(long pointId) {
        FirebaseWait.forWrite(collection().document(String.valueOf(pointId)).delete());
    }
}
