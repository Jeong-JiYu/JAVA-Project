import java.awt.*;
import java.io.IOException;
import java.math.BigInteger;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

public class AccountBookGUI extends JFrame {
    private static final String APP_TITLE = "지유의 가계부";

    // 내역 관리와 파일 저장을 담당하는 객체
    private AccountBook book = new AccountBook();
    private final Storage files = new FileManager();
    // 내역을 보여 줄 표의 열 구성
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"날짜", "구분", "분류", "금액", "메모"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    // 표의 각 행이 원본 목록의 어느 내역인지 저장
    private final java.util.ArrayList<Integer> rowIndexes = new java.util.ArrayList<>();
    private final JTable table = new JTable(model);
    // 처음에는 현재 연월을 표시하고, 다른 월을 입력해 조회할 수 있음
    private final JTextField month = new JTextField(YearMonth.now().toString(), 7);
    private final JLabel income = new JLabel(), expense = new JLabel(), balance = new JLabel();
    private final JLabel incomeTitle = new JLabel(), expenseTitle = new JLabel(), balanceTitle = new JLabel();
    // 월별 조회가 선택되었는지 저장
    private boolean filtered = false;
    // 선택한 카테고리만 표시하며 null이면 전체 표시
    private String selectedCategory = null;

    public AccountBookGUI() throws IOException {
        super(APP_TITLE);
        // 저장된 내역 불러오기
        for (Transaction t : files.load()) book.addTransaction(t);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(920, 620); // 창의 가로, 세로 크기
        setMinimumSize(new Dimension(760, 520));
        setLocationRelativeTo(null); // 화면 가운데에 창 표시
        JPanel root = new JPanel(new BorderLayout(0, 18));
        root.setBorder(new EmptyBorder(16, 18, 16, 18));
        root.setBackground(new Color(255, 255, 255)); // 전체 배경색
        setContentPane(root);

        // 제목과 월별 조회 영역
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel(APP_TITLE);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 23f));
        header.add(title, BorderLayout.WEST);
        JPanel filter = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 5));
        filter.setOpaque(false);
        filter.add(new JLabel("조회 월"));
        filter.add(month);
        JButton showMonth = new JButton("월별 조회"), showAll = new JButton("전체 보기");
        filter.add(showMonth);
        filter.add(showAll);
        header.add(filter, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        // 수입·지출·잔액 영역과 내역 표
        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        JPanel cards = new JPanel(new GridBagLayout());
        cards.setOpaque(false);
        // 요약 칸의 배치와 크기 비율
        GridBagConstraints cardLayout = new GridBagConstraints();
        cardLayout.gridy = 0;
        cardLayout.fill = GridBagConstraints.BOTH;
        cardLayout.weighty = 1;
        // weightx는 각 칸이 남는 가로 공간을 나누는 비율
        cardLayout.gridx = 0;
        cardLayout.weightx = 1.5;
        cardLayout.insets = new Insets(0, 0, 0, 12);
        cards.add(card(incomeTitle, income, new Color(39, 130, 100)), cardLayout);
        cardLayout.gridx = 1;
        cardLayout.weightx = 1.5;
        cards.add(card(expenseTitle, expense, new Color(210, 95, 95)), cardLayout);
        cardLayout.gridx = 2;
        cardLayout.weightx = 2;
        cardLayout.insets = new Insets(0, 0, 0, 0);
        cards.add(card(balanceTitle, balance, new Color(65, 92, 175)), cardLayout);
        center.add(cards, BorderLayout.NORTH);
        // 표의 행 높이와 선택 방식
        table.setRowHeight(34);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setShowVerticalLines(false);
        table.getTableHeader().setReorderingAllowed(false);
        table.getColumnModel().getColumn(0).setPreferredWidth(100);
        table.getColumnModel().getColumn(4).setPreferredWidth(220);
        JScrollPane scroll = new JScrollPane(table);
        scroll.getViewport().setBackground(Color.WHITE);
        center.add(scroll, BorderLayout.CENTER);
        root.add(center, BorderLayout.CENTER);

        // 화면 아래의 기능 버튼
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        JButton add = new JButton("+ 내역 등록"), edit = new JButton("수정"), delete = new JButton("삭제"), stats = new JButton("카테고리별로 보기");
        actions.add(add);
        actions.add(edit);
        actions.add(delete);
        actions.add(stats);
        root.add(actions, BorderLayout.SOUTH);
        // 버튼을 눌렀을 때 실행할 기능
        showMonth.addActionListener(e -> {
            if (selectedMonth() != null) {
                filtered = true;
                refresh();
            }
        });
        showAll.addActionListener(e -> {
            filtered = false;
            selectedCategory = null;
            refresh();
        });
        month.addActionListener(e -> {
            if (selectedMonth() != null) refresh();
        });
        add.addActionListener(e -> editTransaction(-1));
        edit.addActionListener(e -> {
            int i = selectedIndex();
            if (i >= 0) editTransaction(i);
        });
        delete.addActionListener(e -> deleteTransaction());
        stats.addActionListener(e -> selectCategory());
        refresh();
    }

    // 요약 칸의 배경색, 테두리, 글자색 설정
    private JPanel card(JLabel label, JLabel value, Color color) {
        JPanel p = new JPanel(new GridLayout(2, 1, 0, 5)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);

                Graphics2D rounded = (Graphics2D) g.create();
                rounded.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                rounded.setColor(getBackground());
                rounded.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 22, 22);
                rounded.setColor(Color.BLACK);
                rounded.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 22, 22);
                rounded.dispose();
            }
        };
        p.setOpaque(false);
        p.setBackground(Color.WHITE);
        p.setBorder(new EmptyBorder(11, 13, 11, 13));
        label.setForeground(new Color(66, 66, 66));
        label.setFont(label.getFont().deriveFont(Font.BOLD));
        value.setFont(value.getFont().deriveFont(17f));
        value.setForeground(color);
        p.add(label);
        p.add(value);
        return p;
    }

    // 입력한 연월 확인
    private YearMonth selectedMonth() {
        try {
            return YearMonth.parse(month.getText().trim());
        } catch (DateTimeParseException e) {
            JOptionPane.showMessageDialog(this, "연월을 yyyy-MM 형식으로 입력하세요. ex) 2026-12");
            return null;
        }
    }

    // 내역 표와 선택한 월의 합계 갱신
    private void refresh() {
        YearMonth displayMonth;
        try {
            displayMonth = YearMonth.parse(month.getText().trim());
        } catch (DateTimeParseException e) {
            displayMonth = null;
        }

        BigInteger totalIncome = BigInteger.ZERO;
        BigInteger totalExpense = BigInteger.ZERO;
        model.setRowCount(0);
        rowIndexes.clear();
        List<Transaction> list = book.getTransactions();

        for (int i = 0; i < list.size(); i++) {
            Transaction transaction = list.get(i);
            YearMonth transactionMonth = YearMonth.from(transaction.getDate());
            boolean sameMonth = transactionMonth.equals(displayMonth);

            // 요약 금액은 선택한 월의 모든 거래로 계산
            if (sameMonth) {
                BigInteger amount = BigInteger.valueOf(transaction.getAmount());
                if (transaction.getType().equals("수입")) {
                    totalIncome = totalIncome.add(amount);
                } else {
                    totalExpense = totalExpense.add(amount);
                }
            }

            // 표에 보여 줄 거래만 원본 목록의 위치로 기록
            if (filtered && !sameMonth) {
                continue;
            }
            if (selectedCategory != null && !selectedCategory.equals(transaction.getCategory())) {
                continue;
            }
            rowIndexes.add(i);
        }
        // 원본 내역의 순서는 유지하면서 표에 표시할 순서만 날짜순으로 정렬
        rowIndexes.sort((a, b) -> list.get(a).getDate().compareTo(list.get(b).getDate()));
        for (int index : rowIndexes) {
            Transaction t = list.get(index);
            model.addRow(new Object[]{t.getDate(), t.getType(), t.getCategory(), String.format("%,d원", t.getAmount()), t.getMemo()});
        }
        String monthLabel = displayMonth == null ? "선택한 월" : displayMonth.getMonthValue() + "월";
        incomeTitle.setText(monthLabel + "의 수입");
        expenseTitle.setText(monthLabel + "의 지출");
        balanceTitle.setText(monthLabel + "의 잔액");
        income.setText(String.format("+ %,d원", totalIncome));
        expense.setText(String.format("- %,d원", totalExpense));
        balance.setText(String.format("%,d원", totalIncome.subtract(totalExpense)));
    }

    // 표에서 선택한 내역의 번호 확인
    private int selectedIndex() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "먼저 내역을 선택하세요.");
            return -1;
        }
        // 정렬된 표의 행을 원본 목록의 인덱스로 변환
        return rowIndexes.get(table.convertRowIndexToModel(row));
    }

    // 내역 입력창을 열어 등록 또는 수정
    private void editTransaction(int index) {
        // index가 -1이면 새 내역, 아니면 기존 내역을 수정
        Transaction old = index < 0 ? null : book.getTransaction(index);
        JTextField date = new JTextField(old == null ? LocalDate.now().toString() : old.getDate().toString());
        JComboBox<String> type = new JComboBox<>(new String[]{"지출", "수입"});
        if (old != null) type.setSelectedItem(old.getType());
        JTextField category = new JTextField(old == null ? "" : old.getCategory());
        JTextField amount = new JTextField(old == null ? "" : Long.toString(old.getAmount()));
        JTextField memo = new JTextField(old == null ? "" : old.getMemo());
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 10));
        form.add(new JLabel("날짜 (yyyy-MM-dd)"));
        form.add(date);
        form.add(new JLabel("구분"));
        form.add(type);
        form.add(new JLabel("카테고리"));
        form.add(category);
        form.add(new JLabel("금액"));
        form.add(amount);
        form.add(new JLabel("메모"));
        form.add(memo);
        while (JOptionPane.showConfirmDialog(this, form, index < 0 ? "내역 등록" : "내역 수정", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                LocalDate d = LocalDate.parse(date.getText().trim());
                long n = Long.parseLong(amount.getText().trim());
                // 금액은 양수이고 분류는 비어 있으면 안 됨
                if (n <= 0 || category.getText().trim().isEmpty()) throw new IllegalArgumentException();
                Transaction t = new Transaction(d, (String) type.getSelectedItem(), category.getText().trim(), n, memo.getText().trim());
                AccountBook updated = new AccountBook(book);
                if (index < 0) updated.addTransaction(t);
                else updated.updateTransaction(index, t);
                if (save(updated)) return;
            } catch (DateTimeParseException | IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, "날짜, 분류와 0보다 큰 정수 금액을 확인하세요.");
            }
        }
    }

    // 선택한 내역 삭제
    private void deleteTransaction() {
        int i = selectedIndex();
        if (i < 0) return;

        if (JOptionPane.showConfirmDialog(
                this, "선택한 내역을 삭제할까요?", "삭제 확인",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            AccountBook updated = new AccountBook(book);
            updated.deleteTransaction(i);
            save(updated);
        }
    }

    // 파일 저장에 성공한 목록만 화면에 반영
    private boolean save(AccountBook updated) {
        try {
            files.save(updated.getTransactions());
        } catch (IOException e) {
            JOptionPane.showMessageDialog(
                    this, "저장하지 못했습니다: " + e.getMessage() + "\n저장 폴더의 쓰기 권한과 남은 공간을 확인한 뒤 다시 시도하세요.");
            return false;
        }
        book = updated;
        refresh();
        return true;
    }

    // 저장된 카테고리 중 하나를 선택하여 내역을 필터링
    private void selectCategory() {
        // 월별 조회 중에만 연월을 검사하고, 잘못 입력했으면 선택창을 열지 않음
        YearMonth categoryMonth = null;
        if (filtered) {
            categoryMonth = selectedMonth();
            if (categoryMonth == null) {
                return;
            }
        }

        java.util.Set<String> categories = new java.util.TreeSet<>();
        for (Transaction t : book.getTransactions()) {
            if (categoryMonth == null || YearMonth.from(t.getDate()).equals(categoryMonth)) {
                categories.add(t.getCategory());
            }
        }
        if (categories.isEmpty()) {
            JOptionPane.showMessageDialog(this, "선택할 수 있는 카테고리가 없습니다.");
            return;
        }
        String[] choices = categories.toArray(new String[0]);
        String choice = (String) JOptionPane.showInputDialog(
                this, "보고 싶은 카테고리를 선택하세요.", "카테고리별로 보기",
                JOptionPane.PLAIN_MESSAGE, null, choices, choices[0]);
        if (choice != null) {
            selectedCategory = choice;
            refresh();
        }
    }

    // 가계부 창 실행
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                new AccountBookGUI().setVisible(true);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null, "프로그램을 시작할 수 없습니다: " + e.getMessage());
            }
        });
    }
}