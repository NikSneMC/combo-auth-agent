package org.figrja.combo_auth_ahent;

import com.google.gson.Gson;

public class KOSTblL {
  private static final Gson gson = new Gson();

  public static <T> T fromGson(String json, Class<T> classOfT) {
    return gson.fromJson(json, classOfT);
  }

  public static String toGson(Object json) {
    return gson.toJson(json);
  }
}
