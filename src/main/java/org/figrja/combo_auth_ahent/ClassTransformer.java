package org.figrja.combo_auth_ahent;

import org.figrja.combo_auth_ahent.config.debuglogger.LoggerMain;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

public class ClassTransformer {
  static LoggerMain LOGGER = Premain.LOGGER;

  private static volatile int ASM = Opcodes.ASM9;
  private static volatile boolean asmChecked = false;

  private static void checkASM() {
    if (!asmChecked) {
      synchronized (ClassTransformer.class) {
        if (!asmChecked) {
          if (System.getProperty("java.version").startsWith("1.8")) {
            ASM = Opcodes.ASM5;
          } else {
            ASM = Opcodes.ASM9;
          }
          asmChecked = true;
        }
      }
    }
  }

  public static byte[] start(byte[] classfileBuffer) {
    checkASM();
    ClassReader cr = new ClassReader(classfileBuffer);
    PreCV preCV = new PreCV(ASM);
    cr.accept(preCV, 0);
    LOGGER.info("Discovered indices: url=" + preCV.getVelocityURLIndex() +
        " secret=" + preCV.getVelocitySecretIndex() +
        " hash=" + preCV.getVelocityServerIdHashIndex());
    cr.accept(preCV, 0);
    try {
      ClassWriter cw = new ClassWriter(cr, ClassWriter.COMPUTE_FRAMES);
      SWCV swCV = new SWCV(ASM, cw,
          preCV.getVelocityURLIndex(),
          preCV.getVelocitySecretIndex(),
          preCV.getVelocityServerIdHashIndex(),
          preCV.getBungeeCordURLIndex());
      cr.accept(swCV, 0);
      System.out.println("[combo_auth/info] combo_auth has been enabled!");
      return cw.toByteArray();
    } catch (Throwable t) {
      t.printStackTrace();
      LOGGER.info("Transformation failed: " + t);
      return null;
    }
  }
}
