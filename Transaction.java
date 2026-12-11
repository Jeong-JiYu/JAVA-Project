import java.time.LocalDate;

// 수입 또는 지출 한 건의 정보를 저장
public class Transaction {
    // 날짜와 수입·지출 구분, 분류, 금액, 메모
    private final LocalDate date;
    private final String type;
    private final String category;
    private final long amount;
    private final String memo;

    // 내역을 만들 때 각 항목을 저장
    public Transaction(LocalDate date, String type, String category, long amount, String memo) {
        this.date = date;
        this.type = type;
        this.category = category;
        this.amount = amount;
        this.memo = memo;
    }

    // 저장된 항목을 반환하는 메소드
    public LocalDate getDate() {
        return date;
    }

    public String getType() {
        return type;
    }

    public String getCategory() {
        return category;
    }

    public long getAmount() {
        return amount;
    }

    public String getMemo() {
        return memo;
    }
}
