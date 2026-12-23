package live.krikbuzz.common;

public record ApiError(Detail error) {
    public record Detail(String code, String message) {}
}
