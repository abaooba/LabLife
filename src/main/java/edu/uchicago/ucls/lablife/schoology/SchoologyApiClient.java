package edu.uchicago.ucls.lablife.schoology;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import edu.uchicago.ucls.lablife.schoology.dto.SchoologyAssignment;
import edu.uchicago.ucls.lablife.schoology.dto.SchoologyCourse;
import edu.uchicago.ucls.lablife.schoology.dto.SchoologyGrade;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.TreeMap;
import java.util.UUID;

public class SchoologyApiClient {

    private static final String BASE_URL = "https://api.schoology.com/v1";

    private final String consumerKey;
    private final String consumerSecret;
    private final Gson gson = new Gson();

    public SchoologyApiClient(String consumerKey, String consumerSecret) {
        this.consumerKey    = consumerKey;
        this.consumerSecret = consumerSecret;
    }

    /** Returns all sections (courses) the authenticated user is enrolled in. */
    public List<SchoologyCourse> getUserSections(String userId) throws Exception {
        String url = BASE_URL + "/users/" + userId + "/sections";
        JsonObject body = getJson(url);
        List<SchoologyCourse> result = new ArrayList<>();
        JsonElement el = body.get("section");
        if (el == null || !el.isJsonArray()) return result;
        for (JsonElement item : el.getAsJsonArray()) {
            result.add(gson.fromJson(item, SchoologyCourse.class));
        }
        return result;
    }

    /** Returns each enrolled section's grades, including the final/overall grade. */
    public List<SchoologyGrade> getUserGrades(String userId) throws Exception {
        String url = BASE_URL + "/users/" + userId + "/grades";
        JsonObject body = getJson(url);
        List<SchoologyGrade> result = new ArrayList<>();
        JsonElement el = body.get("section");
        if (el == null || !el.isJsonArray()) return result;
        for (JsonElement item : el.getAsJsonArray()) {
            result.add(gson.fromJson(item, SchoologyGrade.class));
        }
        return result;
    }

    /** Returns all assignments for the given section (course). */
    public List<SchoologyAssignment> getSectionAssignments(String sectionId) throws Exception {
        String url = BASE_URL + "/sections/" + sectionId + "/assignments";
        JsonObject body = getJson(url);
        List<SchoologyAssignment> result = new ArrayList<>();
        JsonElement el = body.get("assignment");
        if (el == null || !el.isJsonArray()) return result;
        for (JsonElement item : el.getAsJsonArray()) {
            result.add(gson.fromJson(item, SchoologyAssignment.class));
        }
        return result;
    }

    private JsonObject getJson(String url) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
        conn.setRequestMethod("GET");
        conn.setRequestProperty("Authorization", buildOAuthHeader("GET", url));
        conn.setRequestProperty("Accept", "application/json");

        int status = conn.getResponseCode();
        if (status != 200) {
            throw new RuntimeException("Schoology API error " + status);
        }

        try (InputStream in = conn.getInputStream()) {
            return gson.fromJson(new String(in.readAllBytes(), StandardCharsets.UTF_8), JsonObject.class);
        }
    }

    private String buildOAuthHeader(String method, String url) throws Exception {
        String nonce     = UUID.randomUUID().toString().replace("-", "");
        String timestamp = String.valueOf(System.currentTimeMillis() / 1000);

        TreeMap<String, String> params = new TreeMap<>();
        params.put("oauth_consumer_key",     consumerKey);
        params.put("oauth_nonce",            nonce);
        params.put("oauth_signature_method", "HMAC-SHA1");
        params.put("oauth_timestamp",        timestamp);
        params.put("oauth_version",          "1.0");

        StringBuilder paramStr = new StringBuilder();
        params.forEach((k, v) -> {
            if (paramStr.length() > 0) paramStr.append("&");
            paramStr.append(encode(k)).append("=").append(encode(v));
        });

        String baseString = method.toUpperCase()
                + "&" + encode(url)
                + "&" + encode(paramStr.toString());

        String signingKey = encode(consumerSecret) + "&";
        Mac mac = Mac.getInstance("HmacSHA1");
        mac.init(new SecretKeySpec(signingKey.getBytes(StandardCharsets.UTF_8), "HmacSHA1"));
        String signature = Base64.getEncoder().encodeToString(
                mac.doFinal(baseString.getBytes(StandardCharsets.UTF_8)));

        params.put("oauth_signature", signature);
        StringBuilder header = new StringBuilder("OAuth ");
        boolean[] first = {true};
        params.forEach((k, v) -> {
            if (!first[0]) header.append(", ");
            header.append(k).append("=\"").append(encode(v)).append("\"");
            first[0] = false;
        });
        return header.toString();
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
