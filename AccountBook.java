import java.util.ArrayList;
import java.util.List;

// 가계부 내역 목록을 관리
public class AccountBook {
    // 내역을 저장하는 리스트
    private final ArrayList<Transaction> transactions;

    public AccountBook() {
        transactions = new ArrayList<>();
    }

    // 저장할 변경 사항을 원본과 분리해서 준비
    public AccountBook(AccountBook original) {
        transactions = new ArrayList<>(original.transactions);
    }

    // 내역 추가, 조회, 수정, 삭제
    public void addTransaction(Transaction t) {
        transactions.add(t);
    }

    public Transaction getTransaction(int index) {
        return transactions.get(index);
    }

    public void updateTransaction(int index, Transaction t) {
        transactions.set(index, t);
    }

    public void deleteTransaction(int index) {
        transactions.remove(index);
    }

    // 원본 리스트가 직접 변경되지 않도록 복사본 반환
    public List<Transaction> getTransactions() {
        return new ArrayList<>(transactions);
    }
}
