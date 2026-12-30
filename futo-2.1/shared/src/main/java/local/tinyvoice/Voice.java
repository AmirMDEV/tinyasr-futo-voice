package local.tinyvoice;
public final class Voice {
    static { System.loadLibrary("voice"); }
    public static native long load(String path, String vad);
    public static native long begin(long model, String language);
    public static native byte[] feed(long session, short[] samples, int length);
    public static native void closeSession(long session);
    public static native void unload(long model);
}
