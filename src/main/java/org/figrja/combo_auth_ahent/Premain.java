package org.figrja.combo_auth_ahent;

import org.figrja.combo_auth_ahent.config.Config;
import org.figrja.combo_auth_ahent.config.debuglogger.Debug;
import org.figrja.combo_auth_ahent.config.debuglogger.DebugAll;
import org.figrja.combo_auth_ahent.config.debuglogger.Logger;
import org.figrja.combo_auth_ahent.config.debuglogger.LoggerMain;

import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.security.ProtectionDomain;
import java.util.Objects;

public class Premain implements ClassFileTransformer {

  public static volatile LoggerMain LOGGER = new Logger("combo_auth");
  static volatile Config config;
  static volatile Instrumentation ins;

  public void setLogger(LoggerMain LOGGER) {
    Premain.LOGGER = LOGGER;
  }

  public Premain() {
    LOGGER.info("start load");
    try {
      config = new auth().onInitializeServer();
      LOGGER.info("loadded");
    } catch (Throwable e) {
      e.printStackTrace();
    }

    if (config.getGebugStatus() != null) {
      LOGGER.info(config.getGebugStatus());
      if (config.getGebugStatus().equals("detail")) {
        LOGGER = new Debug("combo_auth");
      }
      if (config.getGebugStatus().equals("all")) {
        LOGGER = new DebugAll("combo_auth");
      }
    }

    checkauth.initCacheAsync();
  }

  public static void newClass() {
    LOGGER.info("first authentication");
  }

  public static void premain(String args, Instrumentation inst) {
    ins = inst;
    inst.addTransformer(new Premain());
  }

  @Override
  public byte[] transform(ClassLoader loader, String className, Class<?> classBeingRedefined,
    ProtectionDomain protectionDomain, byte[] classfileBuffer) {
    if (Objects.equals(className, "net/md_5/bungee/Bootstrap") ||
        Objects.equals(className, "com/velocitypowered/proxy/Velocity")) {
    } else if (Objects.equals(className, "net/minecraft/bundler/Main")) {
        LOGGER.info("hiii vanila!!!");
    } else if (Objects.equals(className, "com/mojang/authlib/yggdrasil/YggdrasilMinecraftSessionService") ||
        Objects.equals(className, "net/md_5/bungee/connection/InitialHandler") ||
        Objects.equals(className, "com/velocitypowered/proxy/connection/client/InitialLoginSessionHandler")) {
        try {
            return ClassTransformer.start(classfileBuffer);
        } catch (Throwable e) {
            e.printStackTrace();
            throw new RuntimeException(e);
        }
    }
    return classfileBuffer;
}

  public static <T> T fromGson(String json, Class<T> classOfT) {
    LOGGER.debugRes("start transform");
    return KOSTblL.fromGson(json, classOfT);
  }

  public static String toGson(Object json) {
    LOGGER.debugRes("start transform");
    return KOSTblL.toGson(json);
  }
}
