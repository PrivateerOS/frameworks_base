package com.android.liveimage.picker;

import android.os.AsyncTask;
import android.util.Log;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.FileInputStream;
import java.net.URL;
import java.util.Arrays;

import javax.net.ssl.HttpsURLConnection;


public class DownloadAsyncTask extends AsyncTask<String, Long, Integer> {

    private static final String TAG = "DownloadAsyncTask";

    private static final int READ_BUFFER_SIZE = 64 * 1024;
    private static final String GSI_LIST_URL = "/data/gsi.html";

    interface DownloadListener {
        void onDownloadToStringResult(Integer result, String downloadedString);
    }

    private DownloadListener mListener;

    // String
    private StringBuilder mStringBuilder;


    DownloadAsyncTask(DownloadListener listener) {
        mListener = listener;
    }

    @Override
    protected Integer doInBackground(String... strings) {
        Log.d(TAG, "doInBackground()");

        InputStream stream = null;
        HttpsURLConnection httpsConnection = null;
        try {

            if (GSI_LIST_URL.startsWith("https")) {
                URL url = new URL(GSI_LIST_URL);
                httpsConnection = (HttpsURLConnection) url.openConnection();
                httpsConnection.setReadTimeout(3000);
                httpsConnection.setConnectTimeout(3000);
                httpsConnection.setRequestMethod("GET");
                httpsConnection.setDoInput(true);
                httpsConnection.connect();
    
                int responseCode = httpsConnection.getResponseCode();
                if (httpsConnection.getResponseCode() != HttpsURLConnection.HTTP_OK) {
                    throw new IOException("HTTP error code: " + responseCode);
                }
                stream = httpsConnection.getInputStream();
            } else {
                stream = new FileInputStream(GSI_LIST_URL);
            }

            stream = new BufferedInputStream(stream);

            byte[] bytes = new byte[READ_BUFFER_SIZE];
            int numBytesRead;


            mStringBuilder = new StringBuilder();

            while ((numBytesRead = stream.read(bytes, 0, READ_BUFFER_SIZE)) != -1) {
                mStringBuilder.append(new String(Arrays.copyOf(bytes, numBytesRead)));
            }
            return 0;

        } catch (Exception e) {
            e.printStackTrace();
            return -1;

        } finally {
            try {
                if (stream != null) {
                    stream.close();
                    stream = null;
                }
            } catch (IOException e) {
                // ignore
            }

            if (httpsConnection != null) {
                httpsConnection.disconnect();
                httpsConnection = null;
            }
        }
    }

    @Override
    protected void onPostExecute(Integer s) {
        Log.d(TAG, "onPostExecute(): " + s);
        mListener.onDownloadToStringResult(s, mStringBuilder.toString());
    }
}
