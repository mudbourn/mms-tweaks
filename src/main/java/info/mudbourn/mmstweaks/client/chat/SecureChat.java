package info.mudbourn.mmstweaks.client.chat;

public final class SecureChat {

    private static boolean enforced;

    private SecureChat() {
    }

    public static boolean enforced() {
        return enforced;
    }

    public static void enforced(boolean value) {
        enforced = value;
    }
}
