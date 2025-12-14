import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.*;
import java.util.List;

public class Main extends JFrame {
    private JTextField nodeCountField;
    private JTextField loopCountField;
    private JTextArea graphDisplay;
    private JLabel timeLabel;
    private JButton generateButton;
    private JButton calculateButton;

    private int[][] adjacencyMatrix;
    private int nodeCount;

    public Main() {
        setTitle("Расчёт петель в направленном графе (по Мейсону)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(800, 600);
        setLocationRelativeTo(null);

        initComponents();
        layoutComponents();
    }

    private void initComponents() {
        nodeCountField = new JTextField("5", 5);
        loopCountField = new JTextField("3", 5);
        graphDisplay = new JTextArea(10, 40);
        graphDisplay.setEditable(false);
        graphDisplay.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        timeLabel = new JLabel("Время расчёта: —", JLabel.LEFT);
        timeLabel.setFont(new Font("Arial", Font.BOLD, 14));

        generateButton = new JButton("Сгенерировать граф");
        calculateButton = new JButton("Рассчитать петли");

        generateButton.addActionListener(this::onGenerate);
        calculateButton.addActionListener(this::onCalculate);
    }

    private void layoutComponents() {
        setLayout(new BorderLayout(10, 10));

        // Панель ввода
        JPanel inputPanel = new JPanel(new FlowLayout());
        inputPanel.setBorder(BorderFactory.createTitledBorder("Параметры графа"));
        inputPanel.add(new JLabel("Количество узлов:"));
        inputPanel.add(nodeCountField);
        inputPanel.add(new JLabel("Желаемое кол-во петель (для генерации):"));
        inputPanel.add(loopCountField);
        inputPanel.add(generateButton);

        // Панель отображения графа
        JPanel graphPanel = new JPanel(new BorderLayout());
        graphPanel.setBorder(BorderFactory.createTitledBorder("Сгенерированный граф (матрица смежности)"));
        graphPanel.add(new JScrollPane(graphDisplay), BorderLayout.CENTER);

        // Панель расчёта
        JPanel calcPanel = new JPanel(new BorderLayout());
        calcPanel.setBorder(BorderFactory.createTitledBorder("Расчёт"));
        calcPanel.add(timeLabel, BorderLayout.NORTH);
        calcPanel.add(calculateButton, BorderLayout.SOUTH);

        // Сборка
        add(inputPanel, BorderLayout.NORTH);
        add(graphPanel, BorderLayout.CENTER);
        add(calcPanel, BorderLayout.SOUTH);
    }

    private void onGenerate(ActionEvent e) {
        try {
            nodeCount = Integer.parseInt(nodeCountField.getText().trim());
            if (nodeCount < 1 || nodeCount > 20) {
                throw new IllegalArgumentException("Узлов должно быть от 1 до 20");
            }

            adjacencyMatrix = generateRandomDigraph(nodeCount);
            displayGraph();
            timeLabel.setText("Время расчёта: —");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Ошибка: " + ex.getMessage(), "Ошибка ввода", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onCalculate(ActionEvent e) {
        if (adjacencyMatrix == null) {
            JOptionPane.showMessageDialog(this, "Сначала сгенерируйте граф!", "Ошибка", JOptionPane.WARNING_MESSAGE);
            return;
        }

        long start = System.nanoTime();
        int loopCount = countSimpleLoops(adjacencyMatrix);
        long end = System.nanoTime();

        double durationMs = (end - start) / 1_000_000.0;
        timeLabel.setText(String.format("Найдено петель: %d | Время: %.3f мс", loopCount, durationMs));
    }

    // Генерация случайного направленного графа с попыткой добавить ~loopCount петель
    private int[][] generateRandomDigraph(int n) {
        int[][] matrix = new int[n][n];
        Random rand = new Random();

        // Инициализируем случайными рёбрами (40% плотность)
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (rand.nextDouble() < 0.4) {
                    matrix[i][j] = 1;
                }
            }
        }

        // Гарантированно добавим self-loops (петли длины 1)
        int targetLoops = Math.min(n, Math.max(0, Integer.parseInt(loopCountField.getText().trim())));
        List<Integer> nodes = new ArrayList<>();
        for (int i = 0; i < n; i++) nodes.add(i);
        Collections.shuffle(nodes);
        for (int i = 0; i < targetLoops && i < nodes.size(); i++) {
            int v = nodes.get(i);
            matrix[v][v] = 1; // self-loop
        }

        return matrix;
    }

    // Подсчёт ВСЕХ простых циклов длиной 1, 2 и 3 (можно расширить)
    private int countSimpleLoops(int[][] adj) {
        int n = adj.length;
        Set<List<Integer>> loops = new HashSet<>(); // для исключения дубликатов (A→B→A и B→A→B — один цикл)

        // Петли длины 1: A → A
        for (int i = 0; i < n; i++) {
            if (adj[i][i] == 1) {
                loops.add(Arrays.asList(i));
            }
        }

        // Петли длины 2: A → B → A, A ≠ B
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (i != j && adj[i][j] == 1 && adj[j][i] == 1) {
                    List<Integer> loop = Arrays.asList(Math.min(i, j), Math.max(i, j)); // нормализуем
                    loops.add(loop);
                }
            }
        }

        // Петли длины 3: A → B → C → A, все вершины различны
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                for (int k = 0; k < n; k++) {
                    if (i != j && j != k && i != k &&
                            adj[i][j] == 1 && adj[j][k] == 1 && adj[k][i] == 1) {
                        // Нормализуем цикл: начинаем с минимальной вершины и выбираем направление с меньшим следующим
                        List<Integer> cycle = Arrays.asList(i, j, k);
                        List<Integer> rotated1 = Arrays.asList(j, k, i);
                        List<Integer> rotated2 = Arrays.asList(k, i, j);
                        List<Integer> reversed = Arrays.asList(i, k, j);
                        List<Integer> revRot1 = Arrays.asList(k, j, i);
                        List<Integer> revRot2 = Arrays.asList(j, i, k);

                        List<List<Integer>> variants = Arrays.asList(cycle, rotated1, rotated2, reversed, revRot1, revRot2);
                        List<Integer> canonical = variants.stream().min(Comparator.comparing(Object::toString)).get();
                        loops.add(canonical);
                    }
                }
            }
        }

        return loops.size();
    }

    private void displayGraph() {
        StringBuilder sb = new StringBuilder();
        sb.append("Матрица смежности (").append(nodeCount).append(" узлов):\n");
        sb.append("   ");
        for (int i = 0; i < nodeCount; i++) {
            sb.append(String.format("%2d ", i));
        }
        sb.append("\n");
        for (int i = 0; i < nodeCount; i++) {
            sb.append(String.format("%2d ", i));
            for (int j = 0; j < nodeCount; j++) {
                sb.append(String.format("%2d ", adjacencyMatrix[i][j]));
            }
            sb.append("\n");
        }
        graphDisplay.setText(sb.toString());
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) { }
            new Main().setVisible(true);
        });
    }
}