package mathgroupproject;

import javafx.application.Application;
import javafx.geometry.*;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.scene.Node;
import javafx.scene.chart.*;
import java.util.Random;

public class HybridCipherApp extends Application {

    /* ================= CORE STATE ================= */

    private int keySize = 3;
    private int[][] keyMatrix = new int[6][6];
    private int shift;
    private Random rand = new Random();

    private long lastEncTimeNs = 1;
    private long lastDecTimeNs = 1;

    /* ================= UI ================= */

    private TextArea inputArea, outputArea;
    private TextField[][] keyFields = new TextField[6][6];
    private TextField shiftField;
    private ComboBox<String> keySizeBox;
    private GridPane keyGrid;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {

        inputArea = new TextArea();
        inputArea.setPrefHeight(100);

        outputArea = new TextArea();
        outputArea.setPrefHeight(100);
        outputArea.setEditable(false);

        shiftField = new TextField();
        shiftField.setEditable(false);
        shiftField.setPrefWidth(80);

        keySizeBox = new ComboBox<>();
        keySizeBox.getItems().addAll("2 x 2", "3 x 3", "4 x 4", "5 x 5", "6 x 6");
        keySizeBox.setValue("3 x 3");
        keySizeBox.setOnAction(e -> {
            keySize = Integer.parseInt(keySizeBox.getValue().substring(0, 1));
            rebuildKeyGrid();
        });

        keyGrid = new GridPane();
        keyGrid.setHgap(6);
        keyGrid.setVgap(6);
        keyGrid.setAlignment(Pos.CENTER);

        for (int i = 0; i < 6; i++)
            for (int j = 0; j < 6; j++) {
                keyFields[i][j] = new TextField();
                keyFields[i][j].setPrefWidth(45);
                keyFields[i][j].setAlignment(Pos.CENTER);
            }

        rebuildKeyGrid();

        VBox shiftBox = new VBox(5, new Label("Shift"), shiftField);
        shiftBox.setAlignment(Pos.TOP_CENTER);

        HBox keySection = new HBox(20, keyGrid, shiftBox);
        keySection.setAlignment(Pos.CENTER);

        Button enc = new Button("Encrypt");
        Button dec = new Button("Decrypt");
        Button graph = new Button("Show Time Graphs");

        enc.setStyle("""
            -fx-background-color:#4CAF50;
            -fx-text-fill:white;
            -fx-font-weight:bold;
        """);

        dec.setStyle("""
            -fx-background-color:#2196F3;
            -fx-text-fill:white;
            -fx-font-weight:bold;
        """);

        graph.setStyle("""
            -fx-background-color:#9C27B0;
            -fx-text-fill:white;
            -fx-font-weight:bold;
        """);


        enc.setOnAction(e -> encryptAction());
        dec.setOnAction(e -> decryptAction());
        graph.setOnAction(e -> chooseGraph());

        Button testBtn = new Button("Run Reversibility Test");
            testBtn.setStyle("""
            -fx-background-color:#FF9800;
            -fx-text-fill:white;
            -fx-font-weight:bold;
            """);
        testBtn.setOnAction(e -> runReversibilityTest());

        HBox buttons = new HBox(15, enc, dec, graph, testBtn);
        buttons.setAlignment(Pos.CENTER);


        VBox root = new VBox(18,
                title("Hybrid Hill Cipher"),
                section("Key Configuration", keySizeBox),
                section("Input Text", inputArea),
                buttons,
                section("Output Text", outputArea),
                section("Key Matrix & Shift", keySection)
        );

        root.setPadding(new Insets(20));
        root.setStyle("""
    -fx-background-color: linear-gradient(to bottom right, #EEF2F7, #DDE6F0);
    """);
        

        stage.setTitle("Hybrid Cipher App");
        stage.setScene(new Scene(root, 850, 850));
        stage.show();
    }
    
    private void runReversibilityTest() {
    Stage testStage = new Stage();
    TextArea resultArea = new TextArea();
    resultArea.setEditable(false);
    resultArea.setPrefHeight(500);
    resultArea.setWrapText(true);

    StringBuilder report = new StringBuilder();
    report.append("=== REVERSIBILITY TEST REPORT ===\n\n");

    // Test messages
    String[] testMessages = {
        "HELLO",
        "THEQUICKBROWNFOXJUMPSOVERTHELAZYDOG",
        "AAAAAAAAAAAAAAA",
        "LINEARALGEBRA",
        "ABCDEFGHIJKLMNOPQRSTUVWXYZ",
        "A",
        generateRandomText(100),
        generateRandomText(500)
    };

    String[] messageLabels = {
        "Short message (5 chars)",
        "Pangram (35 chars)",
        "Repeated characters (15 chars)",
        "Medium message (14 chars)",
        "Full alphabet (26 chars)",
        "Single character",
        "Random text (100 chars)",
        "Random text (500 chars)"
    };

    int totalTests = 0;
    int passedTests = 0;
    int failedTests = 0;

    // Test each key size
    for (int size = 2; size <= 6; size++) {
        keySize = size;
        report.append("--- Key Size: ").append(size).append("x").append(size).append(" ---\n");

        int sizePassCount = 0;

        // Test multiple random keys for each size
        for (int keyNum = 1; keyNum <= 5; keyNum++) {
            generateKey();

            // Test each message type
            for (int msgIdx = 0; msgIdx < testMessages.length; msgIdx++) {
                totalTests++;
                String original = testMessages[msgIdx];
                String label = messageLabels[msgIdx];

                try {
                    // Encrypt
                    String encrypted = encryptHill(original);

                    // Store original length for decryption
                    int origLen = original.replaceAll("[^A-Za-z]", "").length();
                    shiftField.setUserData(origLen);

                    // Decrypt
                    String decrypted = decryptHill(encrypted);

                    // Remove non-letters from original for comparison
                    String origLettersOnly = original.replaceAll("[^A-Za-z]", "").toUpperCase();

                    // Check if reversible
                    boolean matches = decrypted.equals(origLettersOnly);

                    if (matches) {
                        passedTests++;
                        sizePassCount++;
                    } else {
                        failedTests++;
                        report.append("  ❌ FAILED - Key #").append(keyNum)
                              .append(", ").append(label).append("\n");
                        report.append("     Original: ").append(origLettersOnly).append("\n");
                        report.append("     Decrypted: ").append(decrypted).append("\n");
                        report.append("     Encrypted: ").append(encrypted).append("\n\n");
                    }

                } catch (Exception e) {
                    failedTests++;
                    report.append("  ❌ ERROR - Key #").append(keyNum)
                          .append(", ").append(label)
                          .append(": ").append(e.getMessage()).append("\n\n");
                }
            }
        }

        double successRate = (sizePassCount * 100.0) / (testMessages.length * 5);
        report.append("  ✓ Passed: ").append(sizePassCount).append("/")
              .append(testMessages.length * 5)
              .append(String.format(" (%.1f%%)", successRate)).append("\n\n");
    }

    // Summary
    report.append("\n=== OVERALL SUMMARY ===\n");
    report.append("Total Tests: ").append(totalTests).append("\n");
    report.append("Passed: ").append(passedTests).append(" ✓\n");
    report.append("Failed: ").append(failedTests).append(" ❌\n");
    double overallRate = (passedTests * 100.0) / totalTests;
    report.append(String.format("Success Rate: %.2f%%\n", overallRate));
    if (failedTests == 0) report.append("\nALL TESTS PASSED - Cipher is fully reversible!\n");
    else report.append("\nSome tests failed - Review implementation.\n");

    // Statistical analysis
    report.append("\n=== STATISTICAL ANALYSIS ===\n");
    report.append("Tests per key size: ").append(testMessages.length * 5).append("\n");
    report.append("Message types tested: ").append(testMessages.length).append("\n");
    report.append("Keys tested per size: 5\n");
    report.append("Total key-message combinations: ").append(totalTests).append("\n");

    resultArea.setText(report.toString());

    // UI layout
    VBox layout = new VBox(10);
    layout.setPadding(new Insets(15));

    Label title = new Label("Reversibility Test Results");
    title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

    Button exportBtn = new Button("Export Results");
    exportBtn.setOnAction(e -> {
        System.out.println(report.toString());
    });

    Button closeBtn = new Button("Close");
    closeBtn.setOnAction(e -> testStage.close());

    HBox buttonBox = new HBox(10, exportBtn, closeBtn);
    buttonBox.setAlignment(Pos.CENTER);

    layout.getChildren().addAll(title, new Separator(), resultArea, buttonBox);

    Scene scene = new Scene(layout, 700, 600);
    testStage.setTitle("Reversibility Test");
    testStage.setScene(scene);
    testStage.show();
}

/**
 * Generates random uppercase text of specified length
 */
private String generateRandomText(int length) {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < length; i++) {
        sb.append((char) ('A' + rand.nextInt(26)));
    }
    return sb.toString();
}


    /* ================= UI HELPERS ================= */

    private Label title(String text) {
        Label lbl = new Label(text);
        lbl.setStyle("-fx-font-size:20px; -fx-font-weight:bold;");
        return lbl;
    }

    private VBox section(String title, Node content) {
        Label lbl = new Label(title);
        lbl.setStyle("-fx-font-size:15px; -fx-font-weight:bold;");
        VBox box = new VBox(8, lbl, content);
        box.setPadding(new Insets(12));
        box.setStyle("-fx-background-color:white;-fx-border-radius:8;");
        return box;
    }

    private void rebuildKeyGrid() {
        keyGrid.getChildren().clear();
        for (int i = 0; i < keySize; i++)
            for (int j = 0; j < keySize; j++)
                keyGrid.add(keyFields[i][j], j, i);
    }
    
    
    
    private void chooseGraph() {

    ChoiceDialog<String> dialog = new ChoiceDialog<>(
            "Encryption Time",
            "Encryption Time",
            "Decryption Time",
            "Crack Time Estimation"
    );

    dialog.setTitle("Select Graph");
    dialog.setHeaderText("Choose a graph to display");
    dialog.setContentText("Graph type:");

    dialog.showAndWait().ifPresent(choice -> {
        switch (choice) {
            case "Encryption Time":
                showEncryptionGraph();
                break;
            case "Decryption Time":
                showDecryptionGraph();
                break;
            case "Crack Time Estimation":
                showCrackGraph();
                break;
        }
    });
}

   private void showEncryptionGraph() {

    CategoryAxis x = new CategoryAxis();
    NumberAxis y = new NumberAxis();
    x.setLabel("Key Size");
    y.setLabel("Average Time (ns)");

    BarChart<String, Number> chart = new BarChart<>(x, y);
    chart.setTitle("Encryption Time vs Key Size");

    XYChart.Series<String, Number> series = new XYChart.Series<>();
    series.setName("Encryption");

    String text = inputArea.getText();

    for (int k = 2; k <= 6; k++) {
        keySize = k;
        series.getData().add(
            new XYChart.Data<>(k + "x" + k, measureEncrypt(text))
        );
    }

    chart.getData().add(series);
    showChart(chart, "Encryption Performance");
}


   private void showDecryptionGraph() {

    CategoryAxis x = new CategoryAxis();
    NumberAxis y = new NumberAxis();
    x.setLabel("Key Size");
    y.setLabel("Average Time (ns)");

    BarChart<String, Number> chart = new BarChart<>(x, y);
    chart.setTitle("Decryption Time vs Key Size");

    XYChart.Series<String, Number> series = new XYChart.Series<>();
    series.setName("Decryption");

    String text = inputArea.getText();

    for (int k = 2; k <= 6; k++) {
        keySize = k;
        series.getData().add(
            new XYChart.Data<>(k + "x" + k, measureDecrypt(text))
        );
    }

    chart.getData().add(series);
    showChart(chart, "Decryption Performance");
}


 private void showCrackGraph() {

    CategoryAxis x = new CategoryAxis();
    NumberAxis y = new NumberAxis();
    x.setLabel("Key Size");
    y.setLabel("log10(Crack Time in Days)");

    BarChart<String, Number> chart = new BarChart<>(x, y);
    chart.setTitle("Brute-Force Crack Time Estimation");

    XYChart.Series<String, Number> series = new XYChart.Series<>();
    series.setName("Crack Time");

    for (int k = 2; k <= 6; k++) {
        double days = estimateCrackDaysTheoretical(k);
        series.getData().add(
            new XYChart.Data<>(k + "x" + k, Math.log10(days))
        );
    }

    chart.getData().add(series);
    showChart(chart, "Crack Time Estimation");
}


private void showChart(Chart chart, String title) {
    Stage s = new Stage();
    s.setTitle(title);
    s.setScene(new Scene(chart, 700, 500));
    s.show();
}



    /* ================= ENCRYPT / DECRYPT ================= */

    private void encryptAction() {
        generateKey();
        long s = System.nanoTime();
        String out = encryptHill(inputArea.getText());
        lastEncTimeNs = System.nanoTime() - s;

        outputArea.setText(out);
        shiftField.setText(String.valueOf(shift));

        for (int i = 0; i < keySize; i++)
            for (int j = 0; j < keySize; j++)
                keyFields[i][j].setText(String.valueOf(keyMatrix[i][j]));
    }

    private void decryptAction() {
        try {
            for (int i = 0; i < keySize; i++)
                for (int j = 0; j < keySize; j++)
                    keyMatrix[i][j] = Integer.parseInt(keyFields[i][j].getText());

            shift = Integer.parseInt(shiftField.getText());

            long s = System.nanoTime();
            String out = decryptHill(inputArea.getText());
            lastDecTimeNs = System.nanoTime() - s;

            outputArea.setText(out);

        } catch (Exception e) {
            outputArea.setText("Invalid key or shift");
        }
    }

    /* ================= CORE CIPHER ================= */

    private String encryptHill(String text) {
        StringBuilder letters = new StringBuilder();
        for (char c : text.toCharArray())
            if (Character.isLetter(c)) letters.append(Character.toUpperCase(c));

        int originalLen = letters.length();
        while (letters.length() % keySize != 0) letters.append('X');

        StringBuilder out = new StringBuilder();

        for (int i = 0; i < letters.length(); i += keySize)
            for (int col = 0; col < keySize; col++) {
                int sum = 0;
                for (int k = 0; k < keySize; k++)
                    sum += (letters.charAt(i + k) - 'A') * keyMatrix[k][col];
                out.append((char) ('A' + (sum + shift) % 26));
            }

        shiftField.setUserData(originalLen);
        return out.toString();
    }

    private String decryptHill(String text) {
        int[][] invKey = inverseMod26(keyMatrix, keySize);

        StringBuilder letters = new StringBuilder();
        for (char c : text.toCharArray())
            if (Character.isLetter(c))
                letters.append((char) ('A' + (c - 'A' - shift + 26) % 26));

        StringBuilder out = new StringBuilder();

        for (int i = 0; i < letters.length(); i += keySize)
            for (int col = 0; col < keySize; col++) {
                int sum = 0;
                for (int k = 0; k < keySize; k++)
                    sum += (letters.charAt(i + k) - 'A') * invKey[k][col];
                out.append((char) ('A' + sum % 26));
            }

        int len = (int) shiftField.getUserData();
        return out.substring(0, Math.min(len, out.length()));
    }

    /* ================= CRACK TIME ================= */

    private double estimateCrackDaysTheoretical(int n) {

    // Total key space: 26^(n^2)
    double keySpace = Math.pow(26, n * n);

    // Fraction of invertible keys (assumed)
    double invertibleRatio = 0.405;

    // Average case: 50% of key space searched
    double averageCase = 0.5;

    // Attacker speed: 1 billion keys per second
    double keysPerSecond = 1_000_000_000.0;

    // Effective keys to test
    double effectiveKeys = keySpace * invertibleRatio * averageCase;

    // Time in seconds
    double seconds = effectiveKeys / keysPerSecond;

    // Convert to days
    return seconds / 86400.0;
}




    /* ================= GRAPH ================= */

    private void showGraphs() {

    VBox root = new VBox(15);
    root.setPadding(new Insets(15));

    root.getChildren().addAll(
            createEncryptionChart(),
            createDecryptionChart(),
            createCrackChart()
    );
    
    Stage s = new Stage();
    s.setTitle("Performance & Security Analysis");
    s.setScene(new Scene(root, 750, 900));
    s.show();
}
private LineChart<Number, Number> createEncryptionChart() {

    NumberAxis x = new NumberAxis(2, 6, 1);
    NumberAxis y = new NumberAxis();
    x.setLabel("Key Size");
    y.setLabel("Time (ns)");

    LineChart<Number, Number> chart = new LineChart<>(x, y);
    chart.setTitle("Encryption Time vs Key Size");

    XYChart.Series<Number, Number> series = new XYChart.Series<>();
    series.setName("Encryption");

    String text = inputArea.getText();

    for (int k = 2; k <= 6; k++) {
        keySize = k;
        generateKey();
        series.getData().add(new XYChart.Data<>(k, measureEncrypt(text)));
    }

    chart.getData().add(series);
    return chart;
}
private LineChart<Number, Number> createDecryptionChart() {

    NumberAxis x = new NumberAxis(2, 6, 1);
    NumberAxis y = new NumberAxis();
    x.setLabel("Key Size");
    y.setLabel("Time (ns)");

    LineChart<Number, Number> chart = new LineChart<>(x, y);
    chart.setTitle("Decryption Time vs Key Size");

    XYChart.Series<Number, Number> series = new XYChart.Series<>();
    series.setName("Decryption");

    String text = inputArea.getText();

    for (int k = 2; k <= 6; k++) {
        keySize = k;

        // Generate invertible key for graph measurement
        generateInvertibleKey();

        long t = measureDecrypt(text);
        series.getData().add(new XYChart.Data<>(k, t));
    }

    chart.getData().add(series);
    return chart;
}

private LineChart<Number, Number> createCrackChart() {

    NumberAxis x = new NumberAxis(2, 6, 1);
    NumberAxis y = new NumberAxis();
    x.setLabel("Key Size");
    y.setLabel("log10(Crack Time in Days)");

    LineChart<Number, Number> chart = new LineChart<>(x, y);
    chart.setTitle("Brute-Force Crack Time Estimation");

    XYChart.Series<Number, Number> series = new XYChart.Series<>();
    series.setName("Crack Time");

    for (int k = 2; k <= 6; k++) {
        double days = estimateCrackDaysTheoretical(k);
        series.getData().add(new XYChart.Data<>(k, Math.log10(days)));
    }

    chart.getData().add(series);
    return chart;
}


private long measureEncrypt(String t) {
    int runs = 20;
    long total = 0;

    for (int i = 0; i < runs; i++) {
        long s = System.nanoTime();
        encryptHill(t);
        total += (System.nanoTime() - s);
    }
    return total / runs;
}


    private long measureDecrypt(String t) {
    int runs = 20;
    long total = 0;

    for (int i = 0; i < runs; i++) {
        // Generate safe key for testing
        generateInvertibleKey();

        CipherResult r = encryptHillForTest(t);
        long s = System.nanoTime();
        decryptHillForTest(r.text, r.originalLength);
        total += (System.nanoTime() - s);
    }

    lastDecTimeNs = total / runs;
    return lastDecTimeNs;
}

  /**
 * Generates a random key matrix that is invertible mod 26
 * Used only for performance measurements/graphs
 */
private void generateInvertibleKey() {
    while (true) {
        for (int i = 0; i < keySize; i++)
            for (int j = 0; j < keySize; j++)
                keyMatrix[i][j] = rand.nextInt(26);

        // Try to compute inverse; if fails, regenerate
        try {
            inverseMod26(keyMatrix, keySize);
            shift = rand.nextInt(26); // random shift
            break; // success
        } catch (ArithmeticException e) {
            // Key not invertible, try again
        }
    }
}

    /* ================= TEST HELPERS ================= */

    private static class CipherResult {
        String text;
        int originalLength;
        CipherResult(String t, int l) { text = t; originalLength = l; }
    }

    private CipherResult encryptHillForTest(String t) {
        return new CipherResult(encryptHill(t), t.replaceAll("[^A-Za-z]", "").length());
    }

    private String decryptHillForTest(String t, int len) {
        return decryptHill(t);
    }

    /* ================= MATRIX ================= */

    private void generateKey() {
        while (true) {
            for (int i = 0; i < keySize; i++)
                for (int j = 0; j < keySize; j++)
                    keyMatrix[i][j] = rand.nextInt(26);
            if (gcd(determinant(keyMatrix, keySize), 26) == 1) break;
        }
        shift = rand.nextInt(26);
    }

    private int determinant(int[][] m, int n) {
    if (n == 1) return m[0][0];   // ✅ FIX
    if (n == 2)
        return m[0][0]*m[1][1] - m[0][1]*m[1][0];

    int det = 0;
    for (int c = 0; c < n; c++)
        det += ((c % 2 == 0) ? 1 : -1)
                * m[0][c]
                * determinant(minor(m, 0, c, n), n - 1);
    return det;
}


    private int[][] minor(int[][] m, int r, int c, int n) {
        int[][] t = new int[n-1][n-1];
        int rr = 0;
        for (int i=0;i<n;i++) {
            if (i==r) continue;
            int cc=0;
            for (int j=0;j<n;j++) {
                if (j==c) continue;
                t[rr][cc++] = m[i][j];
            }
            rr++;
        }
        return t;
    }

    private int[][] inverseMod26(int[][] m, int n) {
        int det = (determinant(m,n)%26+26)%26;
        int inv = modInverse(det,26);
        int[][] adj = new int[n][n];
        for (int i=0;i<n;i++)
            for (int j=0;j<n;j++) {
                int sign = ((i+j)%2==0)?1:-1;
                int val = sign * determinant(minor(m,i,j,n), n-1);
                adj[j][i] = ((val*inv)%26+26)%26;
            }
        return adj;
    }

    private int gcd(int a, int b) {
        return b==0?Math.abs(a):gcd(b,a%b);
    }

    private int modInverse(int a, int m) {
        for (int x=1;x<m;x++)
            if ((a*x)%m==1) return x;
        throw new ArithmeticException();
    }
}
