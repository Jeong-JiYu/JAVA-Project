import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

// 가계부 내역을 파일에 저장하고 불러오기
public class FileManager implements Storage {
    // 실행 위치에 저장할 파일 이름
    private static final Path FILE_PATH = Paths.get("accountbook.txt").toAbsolutePath();

    // 임시 파일에 쓴 뒤 저장 파일로 교체
    @Override
    public void save(List<Transaction> transactions) throws IOException {
        // 저장 중 오류가 생겨도 기존 파일을 바로 덮어쓰지 않음
        Path temp = Files.createTempFile(FILE_PATH.getParent(), "accountbook-", ".tmp");
        try {
            try (BufferedWriter writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                for (Transaction t : transactions) {
                    writer.write(t.getDate() + "\t" + t.getType() + "\t" + encode(t.getCategory())
                            + "\t" + t.getAmount() + "\t" + encode(t.getMemo()));
                    writer.newLine();
                }
            }
            try {
                Files.move(temp, FILE_PATH, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, FILE_PATH, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    // 파일을 읽어 내역 목록으로 변환
    @Override
    public List<Transaction> load() throws IOException {
        ArrayList<Transaction> result = new ArrayList<>();
        if (!Files.exists(FILE_PATH)) return result;
        try (BufferedReader reader = Files.newBufferedReader(FILE_PATH, StandardCharsets.UTF_8)) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.trim().isEmpty()) continue;
                // 탭으로 구분하며 마지막 빈 메모도 유지
                String[] parts = line.split("\t", -1);
                if (parts.length != 5) throw new IOException(lineNumber + "번째 줄의 형식이 잘못되었습니다.");
                try {
                    LocalDate date = LocalDate.parse(parts[0]);
                    String type = parts[1], category = decode(parts[2]), memo = decode(parts[4]);
                    long amount = Long.parseLong(parts[3]);
                    // 저장된 구분과 금액, 분류가 올바른지 검사
                    if ((!type.equals("수입") && !type.equals("지출")) || category.trim().isEmpty() || amount <= 0)
                        throw new IllegalArgumentException("잘못된 데이터");
                    result.add(new Transaction(date, type, category, amount, memo));
                } catch (java.time.DateTimeException | IllegalArgumentException e) {
                    throw new IOException(lineNumber + "번째 줄을 읽을 수 없습니다.", e);
                }
            }
        }
        return result;
    }

    // 분류나 메모에 탭이 있어도 파일의 열이 나뉘지 않도록 변환
    private String encode(String s) {
        return Base64.getEncoder().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }

    // 저장된 문자열을 원래 내용으로 복원
    private String decode(String s) {
        return new String(Base64.getDecoder().decode(s), StandardCharsets.UTF_8);
    }
}
