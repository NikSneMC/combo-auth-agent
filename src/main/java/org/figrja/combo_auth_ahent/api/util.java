package org.figrja.combo_auth_ahent.api;

import java.util.concurrent.ConcurrentHashMap;

public class util {
  private static final ConcurrentHashMap<String, base> PlayerBase = new ConcurrentHashMap<>();

  public static ConcurrentHashMap<String, base> getPlayerBase() {
    return PlayerBase;
  }
}
