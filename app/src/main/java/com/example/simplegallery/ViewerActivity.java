package com.example.simplegallery;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.os.Bundle;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.MediaController;
import android.widget.VideoView;

public class ViewerActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Uri uri = getIntent().getData();
        if (uri == null) {
            finish();
            return;
        }

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF000000);
        setContentView(root);

        String type = getContentResolver().getType(uri);
        if (type != null && type.startsWith("video/")) {
            VideoView video = new VideoView(this);
            MediaController controls = new MediaController(this);
            controls.setAnchorView(video);
            video.setMediaController(controls);
            video.setVideoURI(uri);
            root.addView(video, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    android.view.Gravity.CENTER));
            video.start();
        } else {
            ImageView image = new ImageView(this);
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            root.addView(image, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT));

            int max = Math.max(
                    getResources().getDisplayMetrics().widthPixels,
                    getResources().getDisplayMetrics().heightPixels);

            new Thread(() -> {
                try {
                    ImageDecoder.Source src = ImageDecoder.createSource(getContentResolver(), uri);
                    Bitmap bmp = ImageDecoder.decodeBitmap(src, (decoder, info, s) -> {
                        int w = info.getSize().getWidth();
                        int h = info.getSize().getHeight();
                        float scale = Math.min(1f, (float) max / Math.max(w, h));
                        decoder.setTargetSize(Math.round(w * scale), Math.round(h * scale));
                    });
                    runOnUiThread(() -> image.setImageBitmap(bmp));
                } catch (Exception e) {
                    runOnUiThread(this::finish);
                }
            }).start();
        }
    }
}
