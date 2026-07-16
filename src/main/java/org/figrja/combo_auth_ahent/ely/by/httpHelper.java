package org.figrja.combo_auth_ahent.ely.by;

import org.figrja.combo_auth_ahent.Premain;
import org.figrja.combo_auth_ahent.config.debuglogger.LoggerMain;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.UnsupportedEncodingException;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Map;
import java.util.UUID;

public class httpHelper {
  private static LoggerMain LOGGER() {
    return Premain.LOGGER;
  }

  public httpHelper() {
  }

  public static String getRequest(URL url) throws Exception {
    StringBuilder result = new StringBuilder();
    LOGGER().debug(url.toString());
    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
    conn.setRequestMethod("GET");
    BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));

    String line;
    try {
      while ((line = reader.readLine()) != null) {
        result.append(line);
      }
    } finally {
      reader.close();
    }
    LOGGER().debug("code: " + conn.getResponseCode());
    return result.toString();
  }

  public static URL constantURL(String url) {
    try {
      return new URL(url);
    } catch (MalformedURLException e) {
      throw new Error("Couldn't create constant for " + url, e);
    }
  }

  public static String buildQuery(Map<String, Object> query) {
    if (query == null) {
      return "";
    }
    StringBuilder builder = new StringBuilder();
    for (Map.Entry<String, Object> entry : query.entrySet()) {
      if (builder.length() > 0) {
        builder.append('&');
      }
      try {
        builder.append(URLEncoder.encode(entry.getKey(), "UTF-8"));
      } catch (UnsupportedEncodingException e) {
        LOGGER().info("Unexpected exception building query");
      }
      if (entry.getValue() != null) {
        builder.append('=');
        try {
          builder.append(URLEncoder.encode(entry.getValue().toString(), "UTF-8"));
        } catch (UnsupportedEncodingException e) {
          LOGGER().info("Unexpected exception building query");
        }
      }
    }
    return builder.toString();
  }

  public static URL concatenateURL(URL url, String query) {
    try {
      if (url.getQuery() != null && url.getQuery().length() > 0) {
        return new URL(url.getProtocol(), url.getHost(), url.getFile() + "&" + query);
      } else {
        return new URL(url.getProtocol(), url.getHost(), url.getFile() + "?" + query);
      }
    } catch (MalformedURLException e) {
      throw new IllegalArgumentException("Could not concatenate given URL with GET arguments!", e);
    }
  }

  public static resultElyGson makeRequest(URL url) throws Exception {
    String jsonResult = getRequest(url);
    LOGGER().debugRes(jsonResult);
    resultElyGson result = Premain.fromGson(jsonResult, resultElyGson.class);
    if (result == null || result.getError() != null) {
      return null;
    }
    return result;
  }

  private static UUID str2uuid(String uuid) {
    String comUUID = uuid.length() == 32 ? uuid.substring(0, 8) +
        "-" + uuid.substring(8, 12) +
        "-" + uuid.substring(12, 16) +
        "-" + uuid.substring(16, 20) +
        "-" + uuid.substring(20) : uuid;
    return UUID.fromString(comUUID);
  }
}
