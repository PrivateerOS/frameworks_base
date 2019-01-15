package com.android.liveimage.picker;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.LiveImageManager;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ListView;
import android.widget.SimpleAdapter;
import android.widget.Toast;
 
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ImageListActivity extends Activity
        implements DownloadAsyncTask.DownloadListener, LiveImageManager.OnStatusChangedListener {

    private static final String TAG = "ImageListActivity";

    private static final String GSI_FOLDER_BASE_URL = "https://www.google.com/";

    public static final String KEY_TITLE = "KEY_TITLE";
    public static final String KEY_FILENAME = "KEY_FILENAME";
    public static final String KEY_SIZE = "KEY_SIZE";

    private DownloadAsyncTask mDownloadAsyncTask;
    private LiveImageManager mLiveImageManager;

    private ListView mListView;
    private List<Map<String, String>> mImageList;

    private int mServiceStatus = LiveImageManager.STATUS_NOT_BOUND;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_image_list);

        mListView = findViewById(R.id.listview);

        mDownloadAsyncTask = new DownloadAsyncTask(this);
        mLiveImageManager = new LiveImageManager(this, this);
    }

    @Override
    protected void onStart() {
        super.onStart();

        mLiveImageManager.bind();

        if (!isConnected()) {
            Toast.makeText(this, "The device is not connected to network", Toast.LENGTH_LONG)
                    .show();

            return;
        }

        if (mDownloadAsyncTask.getStatus() == AsyncTask.Status.PENDING) {
            mDownloadAsyncTask.execute();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();

        if (mDownloadAsyncTask.getStatus() != AsyncTask.Status.PENDING) {
            mDownloadAsyncTask.cancel(false);
        }
        mLiveImageManager.unbind();
    }

    @Override
    public void onDownloadToStringResult(Integer result, String downloadedString) {
        if (result != 0) {
            // TODO error handling
            return;
        }
        Log.d(TAG, "onDownloadToStringResult() " + result + ": " + downloadedString.length());

        String[] lines = downloadedString.split("\\r?\\n");
        mImageList = new ArrayList<>(lines.length);

        for (String line : lines) {
            if (line.length() < 16) {
                continue;
            }

            String[] t = line.split(" ", 3);

            Map<String, String>  map = new HashMap<>();
            map.put(KEY_FILENAME, t[0]);
            map.put(KEY_SIZE, t[1]);
            map.put(KEY_TITLE, t[2]);
            mImageList.add(map);
        }

        String[] from = {KEY_TITLE, KEY_FILENAME};
        int[] to = {android.R.id.text1, android.R.id.text2};

        mListView.setAdapter(new SimpleAdapter(
                this,
                mImageList,
                android.R.layout.simple_expandable_list_item_2,
                from,
                to));

        mListView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> adapterView, View view, int i, long l) {
                Map<String, String> map = mImageList.get(i);
                final String title = map.get(KEY_TITLE);
                final String fileName =  map.get(KEY_FILENAME);
                final long imageSize = Long.valueOf(map.get(KEY_SIZE));

                String message = String.format(
                        Locale.US, "Would you like to download the system image \"%s\" (%dMB)?",
                        title, imageSize/1024/1024);

                AlertDialog alertDialog = new AlertDialog.Builder(ImageListActivity.this).create();

                alertDialog.setMessage(message);

                alertDialog.setButton(AlertDialog.BUTTON_POSITIVE, "Ok",
                        new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface dialog, int which) {
                                if (!isConnected()) {
                                    Toast.makeText(ImageListActivity.this,
                                            "The device is not connected to network",
                                            Toast.LENGTH_LONG).show();
                                } else if (mServiceStatus == LiveImageManager.STATUS_IN_USE) {
                                    Toast.makeText(ImageListActivity.this,
                                            "We are already running in a live image",
                                            Toast.LENGTH_LONG).show();
                                } else if (mServiceStatus != LiveImageManager.STATUS_UNINIT) {
                                    Toast.makeText(ImageListActivity.this,
                                            "Please cancel the on going installation first",
                                            Toast.LENGTH_LONG).show();
                                } else {
                                    mLiveImageManager.start(
                                            Uri.parse(GSI_FOLDER_BASE_URL + fileName),
                                            imageSize);
                                }

                                dialog.dismiss();
                            }
                        });

                alertDialog.setButton(AlertDialog.BUTTON_NEGATIVE, "Cancel",
                        new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface dialog, int which) {
                                dialog.dismiss();
                            }
                        });

                alertDialog.show();
            }
        });
    }


    private boolean isConnected() {
        ConnectivityManager cm =
                (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);

        return cm != null && cm.getActiveNetworkInfo() != null &&
                cm.getActiveNetworkInfo().isConnectedOrConnecting();
    }

    @Override
    public void onStatusChanged(int status, int cause, long progress) {
        Log.d(TAG, "Status: " + status);
        mServiceStatus = status;
    }
}
