package org.figrja.combo_auth_ahent;

import org.figrja.combo_auth_ahent.api.base;
import org.figrja.combo_auth_ahent.api.util;
import org.figrja.combo_auth_ahent.config.SchemaList;
import org.figrja.combo_auth_ahent.config.Config;
import org.figrja.combo_auth_ahent.config.debuglogger.LoggerMain;
import org.figrja.combo_auth_ahent.ely.by.LoginResultGson;
import org.figrja.combo_auth_ahent.ely.by.httpHelper;
import org.figrja.combo_auth_ahent.ely.by.propery;
import org.figrja.combo_auth_ahent.ely.by.resultElyGson;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.*;
import java.lang.reflect.Type;
import java.net.URL;
import java.text.MessageFormat;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public class checkauth {

  private static volatile LoggerMain LOGGER;
  private static volatile Config CONFIG;
  private static volatile boolean initialized = false;
  private static final Object initLock = new Object();

  private static final ThreadLocal<String> profileNameTL = new ThreadLocal<>();
  private static final ThreadLocal<String> serveridTL = new ThreadLocal<>();
  private static final ThreadLocal<Throwable> errorTL = new ThreadLocal<>();
  private static final ThreadLocal<Boolean> notVanilaTL = ThreadLocal.withInitial(() -> false);

  static final ConcurrentHashMap<String, base> playerBase = util.getPlayerBase();

  private Exception lastException = null;

  private static final File CACHE_FILE = new File("agents/combo_auth", "players.json");
  private static final Gson gson = new Gson();
  private static final Type CACHE_TYPE = new TypeToken<ConcurrentHashMap<String, String>>() {
  }.getType();
  private static volatile boolean cacheLoadStarted = false;

  public checkauth() {
    ensureInitialized();
  }

  private static void ensureInitialized() {
    if (!initialized) {
      synchronized (initLock) {
        if (!initialized) {
          if (Premain.config == null) {
            Premain.newClass();
            new Premain();
          }
          LOGGER = Premain.LOGGER;
          CONFIG = Premain.config;
          initialized = true;
        }
      }
    }
  }

  public static void initCacheAsync() {
    if (cacheLoadStarted)
      return;
    cacheLoadStarted = true;
    CompletableFuture.runAsync(() -> {
      if (!CACHE_FILE.exists())
        return;
      try (Reader reader = new FileReader(CACHE_FILE)) {
        Map<String, String> disk = gson.fromJson(reader, CACHE_TYPE);
        if (disk != null) {
          for (Map.Entry<String, String> e : disk.entrySet()) {
            base entry = playerBase.computeIfAbsent(e.getKey(), k -> new base());
            entry.setLast(e.getValue());
          }
        }
        LOGGER.debug("Player cache loaded from disk.");
      } catch (IOException e) {
        LOGGER.debug("Failed to load player cache: " + e.getMessage());
      }
    });
  }

  public HashMap<String, Object> AuthListCheck(String profileName, String serverId) throws Exception {
    Map<String, Object> arguments = new HashMap<>();
    arguments.put("username", profileName);
    arguments.put("serverId", serverId);

    HashMap<String, Object> result = new HashMap<>();
    String lastName = null;
    boolean notVanila = notVanilaTL.get();

    base playerEntry = playerBase.computeIfAbsent(profileName, k -> new base());

    if (!notVanila) {
      String lastAuth = playerEntry.getLast();
      if (lastAuth != null) {
        lastName = lastAuth;
        LOGGER.debug("try last " + lastName);
        result = makeRequest(lastName, arguments, profileName);
        if (result != null) {
          return result;
        }
      }
    }

    for (String name : CONFIG.getAuthList()) {
      if (!Objects.equals(lastName, name)) {
        LOGGER.debug("try " + name);
        result = makeRequest(name, arguments, profileName);
        if (result != null) {
          playerEntry.setLast(name);
          saveCacheAsync();
          return result;
        }
      }
    }

    if (this.lastException != null) {
      throw this.lastException;
    }
    return null;
  }

  private HashMap<String, Object> makeRequest(String schemaName, Map<String, Object> arguments, String profileName) {
    SchemaList authSchema = CONFIG.getAuthSchema().get(schemaName);
    LOGGER.debugRes("in " + authSchema.getUrlCheck());
    URL url = httpHelper.concatenateURL(
        httpHelper.constantURL(authSchema.getUrlCheck()),
        httpHelper.buildQuery(arguments));

    try {
      resultElyGson response = httpHelper.makeRequest(url);
      if (response != null && response.getId() != null) {
        return reBuildproperty(response, schemaName, profileName);
      }
    } catch (Exception e) {
      this.lastException = e;
    }
    return null;
  }

  private HashMap<String, Object> reBuildproperty(resultElyGson response, String schemaName, String profileName)
      throws Exception {
    if (Objects.equals(schemaName, "")) {
      schemaName = "mojang";
    }
    SchemaList authSchema = CONFIG.getAuthSchema().get(schemaName);
    HashMap<String, Object> result = new HashMap<>();
    LOGGER.debug("response not null");
    result.put("name", response.getName());
    result.put("id", response.getId());
    List<propery> properties = new ArrayList<>();

    if (response.getProperties() != null) {
      LOGGER.debug("properties not null");
      if (authSchema.getUrlProperty() != null) {
        LOGGER.debug("custom property");
        LOGGER.debugRes("in " + authSchema.getUrlProperty());
        String propertyUrl = authSchema.getUrlProperty();
        URL pUrl = httpHelper.constantURL(MessageFormat.format(propertyUrl, profileName, response.getId()));
        resultElyGson pr = httpHelper.makeRequest(pUrl);
        if (pr != null) {
          properties.addAll(Arrays.asList(pr.getProperties()));
        } else {
          LOGGER.debug("custom property is null");
          properties.addAll(Arrays.asList(response.getProperties()));
        }
      } else {
        properties.addAll(Arrays.asList(response.getProperties()));
      }
    }

    if (authSchema.getAddProperty() != null) {
      LOGGER.debug("add custom property");
      properties.addAll(Arrays.asList(authSchema.getAddProperty()));
    }

    List<String[]> stringProps = new ArrayList<>();
    for (propery p : properties) {
      stringProps.add(new String[] { p.name(), p.value(), p.signature() });
    }
    result.put("properties", stringProps);

    LOGGER.info("logging from " + schemaName);
    return result;
  }

  public static String reBuildResult(String result) {
    if (result == null)
      result = "";
    String profileName = profileNameTL.get();
    String serverid = serveridTL.get();
    LOGGER.debugRes("been " + profileName + " + " + serverid);
    LOGGER.debugRes(result);

    try {
      HashMap<String, Object> map;
      if (Objects.equals(result, "")) {
        map = new checkauth().AuthListCheck(profileName, serverid);
      } else {
        map = new checkauth().reBuildproperty(
            Premain.fromGson(result, resultElyGson.class),
            "", profileName);
      }

      @SuppressWarnings("unchecked")
      List<String[]> propList = (List<String[]>) map.get("properties");
      propery[] properies = new propery[propList.size()];
      for (int i = 0; i < propList.size(); i++) {
        String[] p = propList.get(i);
        properies[i] = new propery(p[0], p[1], p[2]);
      }

      UUID uuid = (UUID) map.get("id");
      StringBuilder id = new StringBuilder();
      for (String s : uuid.toString().split("-")) {
        id.append(s);
      }

      LoginResultGson loginResultGson = new LoginResultGson(id.toString(), (String) map.get("name"), properies);
      errorTL.set(null);
      String json = Premain.toGson(loginResultGson);
      LOGGER.debugRes(json);
      return json;
    } catch (Exception e) {
      errorTL.set(e);
      return null;
    }
  }

  public static Throwable getError() {
    return errorTL.get();
  }

  public static void setSettings(String name, String serverid) {
    ensureInitialized();
    profileNameTL.set(name);
    serveridTL.set(serverid);
    errorTL.remove();
    notVanilaTL.set(false);
    LOGGER.debugRes("set " + name + " + " + serverid);
  }

  public static void setSettings(String url) {
    ensureInitialized();
    String[] parts = url.split("\\?");
    if (parts.length < 2)
      return;
    String[] params = parts[1].split("&");
    String profileName = null, serverid = null;
    for (String p : params) {
      if (p.startsWith("username=")) {
        profileName = p.split("=", 2)[1];
      } else if (p.startsWith("serverId=")) {
        serverid = p.split("=", 2)[1];
      }
    }
    setSettings(profileName, serverid);
  }

  public static String getURL(String url) {
    notVanilaTL.set(true);
    String profileName = profileNameTL.get();
    String serverid = serveridTL.get();

    if (profileName == null || serverid == null) {
      LOGGER.debug("profileName or serverid not set, returning original URL");
      return url;
    }

    base playerEntry = playerBase.computeIfAbsent(profileName, k -> new base());
    String lastAuth = playerEntry.getLast();
    if (lastAuth != null) {
      LOGGER.debug("try last " + lastAuth);
      Map<String, Object> args = new HashMap<>();
      args.put("username", profileName);
      args.put("serverId", serverid);
      SchemaList schema = CONFIG.getAuthSchema().get(lastAuth);
      if (schema != null) {
        return schema.getUrlCheck() + "?" + httpHelper.buildQuery(args);
      }
    }
    playerEntry.setLast("mojang");
    return url;
  }

  private static void saveCacheAsync() {
    CompletableFuture.runAsync(() -> {
      try {
        CACHE_FILE.getParentFile().mkdirs();
        Map<String, String> toSave = new HashMap<>();
        for (Map.Entry<String, base> e : playerBase.entrySet()) {
          String last = e.getValue().getLast();
          if (last != null) {
            toSave.put(e.getKey(), last);
          }
        }
        File temp = new File(CACHE_FILE.getParentFile(), "combo_auth_players.tmp");
        try (Writer writer = new FileWriter(temp)) {
          gson.toJson(toSave, writer);
        }
        temp.renameTo(CACHE_FILE);
      } catch (IOException e) {
        LOGGER.debug("Async cache save failed: " + e.getMessage());
      }
    });
  }
}
