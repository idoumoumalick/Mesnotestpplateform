package mr.fst.mesnotes;

public class HttpException extends Exception {
    private final int code;

    public HttpException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() { return code; }
}
