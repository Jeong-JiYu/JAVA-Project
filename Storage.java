import java.io.IOException;
import java.util.List;

// 거래 내역을 저장하고 다시 읽는 기능을 정의
public interface Storage {
    void save(List<Transaction> transactions) throws IOException;

    List<Transaction> load() throws IOException;
}
