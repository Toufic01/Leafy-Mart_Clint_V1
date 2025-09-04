package com.example.leafymart_client_v1.Adapter;

import com.android.volley.AuthFailureError;
import com.android.volley.NetworkResponse;
import com.android.volley.Request;
import com.android.volley.Response;
import com.android.volley.toolbox.HttpHeaderParser;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public abstract class VolleyMultipartRequest extends Request<NetworkResponse> {

    private final Response.Listener<NetworkResponse> mListener;
    private final Map<String, String> mHeaders = new HashMap<>();
    private final String boundary = "apiclient-" + System.currentTimeMillis();
    private static final String LINE_FEED = "\r\n";

    public VolleyMultipartRequest(int method, String url,
                                  Response.Listener<NetworkResponse> listener,
                                  Response.ErrorListener errorListener) {
        super(method, url, errorListener);
        this.mListener = listener;
    }

    @Override
    public Map<String, String> getHeaders() throws AuthFailureError {
        return mHeaders;
    }

    @Override
    public String getBodyContentType() {
        return "multipart/form-data;boundary=" + boundary;
    }

    @Override
    public byte[] getBody() throws AuthFailureError {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try {
            // Add text params
            Map<String, String> params = getParams();
            if (params != null && !params.isEmpty()) {
                for (Map.Entry<String, String> entry : params.entrySet()) {
                    bos.write(("--" + boundary + LINE_FEED).getBytes());
                    bos.write(("Content-Disposition: form-data; name=\"" + entry.getKey() + "\"" + LINE_FEED).getBytes());
                    bos.write(("Content-Type: text/plain; charset=UTF-8" + LINE_FEED).getBytes());
                    bos.write(LINE_FEED.getBytes());
                    bos.write(entry.getValue().getBytes("UTF-8"));
                    bos.write(LINE_FEED.getBytes());
                }
            }

            // Add file params
            Map<String, DataPart> files = getByteData();
            if (files != null && !files.isEmpty()) {
                for (Map.Entry<String, DataPart> entry : files.entrySet()) {
                    DataPart filePart = entry.getValue();
                    bos.write(("--" + boundary + LINE_FEED).getBytes());
                    bos.write(("Content-Disposition: form-data; name=\"" + entry.getKey() +
                            "\"; filename=\"" + filePart.getFileName() + "\"" + LINE_FEED).getBytes());
                    bos.write(("Content-Type: " + filePart.getType() + LINE_FEED).getBytes());
                    bos.write(LINE_FEED.getBytes());
                    bos.write(filePart.getContent());
                    bos.write(LINE_FEED.getBytes());
                }
            }

            bos.write(("--" + boundary + "--" + LINE_FEED).getBytes());

        } catch (IOException e) {
            e.printStackTrace();
        }

        return bos.toByteArray();
    }

    @Override
    protected Response<NetworkResponse> parseNetworkResponse(NetworkResponse response) {
        return Response.success(response, HttpHeaderParser.parseCacheHeaders(response));
    }

    @Override
    protected void deliverResponse(NetworkResponse response) {
        mListener.onResponse(response);
    }

    @Override
    protected Map<String, String> getParams() throws AuthFailureError {
        return null;
    }

    protected abstract Map<String, DataPart> getByteData() throws AuthFailureError;

    public static class DataPart {
        private final String fileName;
        private final byte[] content;
        private final String type;

        public DataPart(String fileName, byte[] content, String type) {
            this.fileName = fileName;
            this.content = content;
            this.type = type;
        }

        public String getFileName() { return fileName; }
        public byte[] getContent() { return content; }
        public String getType() { return type; }
    }
}
