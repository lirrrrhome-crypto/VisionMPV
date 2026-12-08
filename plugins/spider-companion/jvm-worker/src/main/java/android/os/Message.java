package android.os;

public final class Message {
    public int what;
    public int arg1;
    public int arg2;
    public Object obj;
    public Bundle data;

    public static Message obtain() { return new Message(); }
    public Bundle getData() {
        if (data == null) data = new Bundle();
        return data;
    }
    public void setData(Bundle b) { this.data = b; }
}
