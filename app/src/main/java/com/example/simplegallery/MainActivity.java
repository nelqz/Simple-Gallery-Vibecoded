package com.example.simplegallery;

import android.Manifest;
import android.app.Activity;
import android.content.ContentUris;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.LruCache;
import android.util.Size;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.ImageView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private static final int COLUMNS = 3;

    private final List<Uri> items = new ArrayList<>();
    private final ExecutorService pool = Executors.newFixedThreadPool(3);
    private final LruCache<Uri, Bitmap> cache = new LruCache<>(150);
    private GridView grid;
    private BaseAdapter adapter;
    private int cell;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        cell = getResources().getDisplayMetrics().widthPixels / COLUMNS;

        grid = new GridView(this);
        grid.setNumColumns(COLUMNS);
        grid.setColumnWidth(cell);
        grid.setHorizontalSpacing(2);
        grid.setVerticalSpacing(2);
        adapter = new GalleryAdapter();
        grid.setAdapter(adapter);
        grid.setOnItemClickListener((p, v, pos, id) -> {
            Intent i = new Intent(this, ViewerActivity.class);
            i.setData(items.get(pos));
            startActivity(i);
        });
        setContentView(grid);

        if (hasPermission()) {
            load();
        } else {
            requestPermissions(permissions(), 1);
        }
    }

    private String[] permissions() {
        return Build.VERSION.SDK_INT >= 33
                ? new String[]{Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO}
                : new String[]{Manifest.permission.READ_EXTERNAL_STORAGE};
    }

    private boolean hasPermission() {
        for (String p : permissions()) {
            if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) return false;
        }
        return true;
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        // On Android 14+ the user may grant only partial access; still load what is allowed.
        load();
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        if (hasPermission()) load();
    }

    private void load() {
        pool.execute(() -> {
            List<Uri> found = new ArrayList<>();
            query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, found);
            query(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, found);
            // Newest first: merge by date taken is overkill, so sort by id descending per type is fine.
            runOnUiThread(() -> {
                items.clear();
                items.addAll(found);
                adapter.notifyDataSetChanged();
            });
        });
    }

    private void query(Uri base, List<Uri> out) {
        String[] cols = {MediaStore.MediaColumns._ID};
        try (Cursor c = getContentResolver().query(
                base, cols, null, null, MediaStore.MediaColumns.DATE_ADDED + " DESC")) {
            if (c == null) return;
            while (c.moveToNext()) {
                out.add(ContentUris.withAppendedId(base, c.getLong(0)));
            }
        } catch (SecurityException ignored) {
        }
    }

    private class GalleryAdapter extends BaseAdapter {
        @Override public int getCount() { return items.size(); }
        @Override public Object getItem(int i) { return items.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override
        public View getView(int pos, View convert, ViewGroup parent) {
            ImageView v = (convert instanceof ImageView) ? (ImageView) convert : new ImageView(MainActivity.this);
            v.setLayoutParams(new GridView.LayoutParams(cell, cell));
            v.setScaleType(ImageView.ScaleType.CENTER_CROP);
            v.setBackgroundColor(0xFFDDDDDD);

            Uri uri = items.get(pos);
            v.setTag(uri);
            Bitmap cached = cache.get(uri);
            if (cached != null) {
                v.setImageBitmap(cached);
            } else {
                v.setImageBitmap(null);
                pool.execute(() -> {
                    try {
                        Bitmap b = getContentResolver().loadThumbnail(uri, new Size(256, 256), null);
                        cache.put(uri, b);
                        runOnUiThread(() -> {
                            if (uri.equals(v.getTag())) v.setImageBitmap(b);
                        });
                    } catch (Exception ignored) {
                    }
                });
            }
            return v;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        pool.shutdownNow();
    }
}
