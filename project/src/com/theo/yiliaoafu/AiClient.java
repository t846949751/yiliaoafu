package com.theo.yiliaoafu;

import android.os.Handler;
import android.os.Looper;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Gemini API 客户端。所有网络请求都在后台线程，回调切回主线程。
 * 接口：https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent
 * 请求头 x-goog-api-key；图片用 inlineData base64。不硬编码任何 Key。
 */
public final class AiClient {
    public static final String MODEL_PRIMARY = "gemini-4-hydrogen";
    public static final String MODEL_FALLBACK = "gemini-3.5-flash";
    private static final String BASE = "https://generativelanguage.googleapis.com/v1beta/models/";
    private static final String SUFFIX = ":generateContent";

    public interface Callback {
        void onSuccess(String text, String model);
        void onError(String chineseMessage);
    }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private AiClient() {}

    public static void generateText(String apiKey, String preferredModel, String prompt, Callback cb) {
        run(null, apiKey, preferredModel, prompt, cb);
    }

    public static void generateWithImage(String apiKey, String preferredModel, byte[] image, String mime,
                                         String prompt, Callback cb) {
        run(image, apiKey, preferredModel, prompt, cb);
    }

    private static void run(final byte[] image, final String apiKey, final String preferredModel,
                            final String prompt, final Callback cb) {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            cb.onError("尚未填写 API Key，请先在设置里填写 Gemini API Key");
            return;
        }
        final String key = apiKey.trim();
        new Thread(() -> {
            String primary = preferredModel == null || preferredModel.isEmpty() ? MODEL_PRIMARY : preferredModel;
            String fallback = MODEL_PRIMARY.equals(primary) ? MODEL_FALLBACK : MODEL_PRIMARY;
            try {
                String text = call(primary, key, prompt, image);
                MAIN.post(() -> cb.onSuccess(text, primary));
                return;
            } catch (ApiException e) {
                // 主模型不存在/不可用则换备用模型；Key 错误、网络错误不再重试
                boolean tryFallback = e.fallbackWorthy && !primary.equals(fallback);
                if (!tryFallback) {
                    MAIN.post(() -> cb.onError(e.getMessage()));
                    return;
                }
                try {
                    String text = call(fallback, key, prompt, image);
                    MAIN.post(() -> cb.onSuccess(text, fallback));
                } catch (ApiException e2) {
                    MAIN.post(() -> cb.onError(e2.getMessage()));
                }
            }
        }, "ai-worker").start();
    }

    private static String call(String model, String key, String prompt, byte[] image) throws ApiException {
        HttpURLConnection conn = null;
        try {
            JSONObject body = new JSONObject();
            JSONArray contents = new JSONArray();
            JSONObject content = new JSONObject();
            content.put("role", "user");
            JSONArray parts = new JSONArray();
            JSONObject textPart = new JSONObject();
            textPart.put("text", prompt);
            parts.put(textPart);
            if (image != null && image.length > 0) {
                JSONObject inline = new JSONObject();
                inline.put("mime_type", "image/jpeg");
                inline.put("data", Base64.encodeToString(image, Base64.NO_WRAP));
                JSONObject imgPart = new JSONObject();
                imgPart.put("inline_data", inline);
                parts.put(imgPart);
            }
            content.put("parts", parts);
            contents.put(content);
            body.put("contents", contents);

            JSONObject cfg = new JSONObject();
            cfg.put("temperature", 0.4);
            cfg.put("maxOutputTokens", 2048);
            body.put("generationConfig", cfg);

            URL url = new URL(BASE + model + SUFFIX);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(20000);
            conn.setReadTimeout(90000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            conn.setRequestProperty("x-goog-api-key", key);
            byte[] payload = body.toString().getBytes(StandardCharsets.UTF_8);
            conn.setFixedLengthStreamingMode(payload.length);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(payload);
            }
            int code = conn.getResponseCode();
            InputStream is = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
            String resp = is == null ? "" : readAll(is);
            if (code >= 200 && code < 300) {
                String text = parseText(resp);
                if (text.isEmpty()) throw new ApiException("AI 没有返回内容，请稍后再试", false);
                return text;
            }
            String apiMsg = parseError(resp);
            boolean fallbackWorthy = code == 400 || code == 404 || code == 405 || code == 500 || code == 502 || code == 503;
            throw new ApiException(friendlyHttpError(code, apiMsg), fallbackWorthy);
        } catch (ApiException e) {
            throw e;
        } catch (java.net.SocketTimeoutException e) {
            throw new ApiException("网络超时，请检查网络后重试", false);
        } catch (java.net.UnknownHostException e) {
            throw new ApiException("无法连接网络，请检查手机网络设置", false);
        } catch (java.net.MalformedURLException e) {
            throw new ApiException("接口地址错误", false);
        } catch (Exception e) {
            String m = e.getMessage();
            throw new ApiException("网络请求失败：" + (m == null ? "未知错误" : m), false);
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String readAll(InputStream is) throws Exception {
        try (InputStream in = is; ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            return new String(bos.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private static String parseText(String resp) {
        try {
            JSONObject root = new JSONObject(resp);
            JSONArray candidates = root.optJSONArray("candidates");
            if (candidates == null || candidates.length() == 0) return "";
            JSONObject cand = candidates.getJSONObject(0);
            JSONObject content = cand.optJSONObject("content");
            if (content == null) return "";
            JSONArray parts = content.optJSONArray("parts");
            if (parts == null) return "";
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < parts.length(); i++) {
                String t = parts.getJSONObject(i).optString("text", "");
                if (!t.isEmpty()) {
                    if (sb.length() > 0) sb.append("\n");
                    sb.append(t);
                }
            }
            return sb.toString().trim();
        } catch (Exception e) {
            return "";
        }
    }

    private static String parseError(String resp) {
        try {
            JSONObject root = new JSONObject(resp);
            JSONObject err = root.optJSONObject("error");
            if (err != null) return err.optString("message", "");
        } catch (Exception ignore) {}
        return "";
    }

    private static String friendlyHttpError(int code, String apiMsg) {
        String detail = apiMsg == null || apiMsg.isEmpty() ? "" : "（" + trimTo(apiMsg, 120) + "）";
        switch (code) {
            case 400: return "请求参数有误或模型不可用" + detail;
            case 401:
            case 403: return "API Key 无效或没有权限，请检查 Key 是否填写正确" + detail;
            case 404: return "模型不存在或接口不可用" + detail;
            case 429: return "请求过于频繁或额度已用完，请稍后再试" + detail;
            case 500:
            case 502:
            case 503: return "AI 服务暂时不可用，请稍后再试" + detail;
            default: return "请求失败（HTTP " + code + "）" + detail;
        }
    }

    private static String trimTo(String s, int n) {
        return s.length() <= n ? s : s.substring(0, n) + "…";
    }

    private static class ApiException extends Exception {
        final boolean fallbackWorthy;
        ApiException(String msg, boolean fallbackWorthy) {
            super(msg);
            this.fallbackWorthy = fallbackWorthy;
        }
    }
}
