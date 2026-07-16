package org.figrja.combo_auth_ahent;

import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;

public class PreCV extends ClassVisitor {
  private int velocityURLIndex = -1;
  private int velocitySecretIndex = -1;
  private int velocityServerIdHashIndex = -1;
  private int bungeeCordURLIndex = -1;

  public PreCV(int api) {
    super(api, null);
  }

  public int getVelocityURLIndex() {
    return velocityURLIndex;
  }

  public int getVelocitySecretIndex() {
    return velocitySecretIndex;
  }

  public int getVelocityServerIdHashIndex() {
    return velocityServerIdHashIndex;
  }

  public int getBungeeCordURLIndex() {
    return bungeeCordURLIndex;
  }

  @Override
  public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
    if (name.equals("handle") && desc.equals("(Lcom/velocitypowered/proxy/protocol/packet/EncryptionResponsePacket;)Z")
        ||
        name.equals("handle") && desc.equals("(Lnet/md_5/bungee/protocol/packet/EncryptionResponse;)V")) {
      return new IndexFinder(api);
    }
    return null;
  }

  private class IndexFinder extends MethodVisitor {
    public IndexFinder(int api) {
      super(api, null);
    }

    @Override
    public void visitLocalVariable(String name, String descriptor, String signature, Label start, Label end,
        int index) {
      if ("url".equals(name)) {
        velocityURLIndex = index;
      } else if ("decryptedSharedSecret".equals(name)) {
        velocitySecretIndex = index;
      } else if ("serverId".equals(name)) {
        velocityServerIdHashIndex = index;
      } else if ("authURL".equals(name)) {
        bungeeCordURLIndex = index;
      }
    }
  }
}
