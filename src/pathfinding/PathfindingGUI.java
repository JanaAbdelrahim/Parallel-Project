package pathfinding;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

public class PathfindingGUI {

    private static final int GRID_ROWS = 15;
    private static final int GRID_COLS = 15;
    private static final long SEED = 42L;

    private static JFrame frame;
    private static GridPanel gridPanel;
    private static JLabel resultLabel;
    private static JLabel modeLabel;
    private static JSpinner requestsSpinner;
    private static JSpinner threadsSpinner;
    private static JComboBox<String> algorithmSelector;

    private static JButton startButton;
    private static JButton goalButton;
    private static JButton wallButton;
    private static JButton clearWallsButton;
    private static JButton randomWallsButton;
    private static JButton sequentialButton;
    private static JButton parallelButton;
    private static JButton compareButton;
    private static JButton clearPathButton;

    private static int[][] weights;

    public static void GUI() {
        SwingUtilities.invokeLater(PathfindingGUI::buildAndShow);
    }

    private static void buildAndShow() {

        int rows = GRID_ROWS;
        int cols = GRID_COLS;
        boolean[][] map = new boolean[rows][cols];

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++)
                map[r][c] = true;
        }

        Grid grid = new Grid(map);

        Cell start = new Cell(0, 0);
        Cell goal = new Cell(rows - 1, cols - 1);

        grid.setStart(start);
        grid.setGoal(goal);

        weights = generateWeights(grid);

        frame = new JFrame("Parallel Pathfinding Visualizer");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1100, 820);
        frame.setLocationRelativeTo(null);
        frame.setLayout(new BorderLayout(10, 10));

        gridPanel = new GridPanel(grid, start, goal);

        JLabel title = new JLabel(
                "Parallel Pathfinding Visualizer",
                SwingConstants.CENTER
        );
        title.setFont(new Font("Arial", Font.BOLD, 26));

        JLabel subtitle = new JLabel(
                "Create a maze and compare Sequential vs Parallel execution",
                SwingConstants.CENTER
        );

        startButton = new JButton("Set Start");
        goalButton = new JButton("Set Goal");
        wallButton = new JButton("Draw Walls");
        clearWallsButton = new JButton("Clear Walls");
        randomWallsButton = new JButton("Random Walls");

        modeLabel = new JLabel("Mode: Draw Walls");

        startButton.addActionListener(e -> {
            gridPanel.setMode(GridPanel.EditMode.START);
            modeLabel.setText("Mode: Set Start");
        });

        goalButton.addActionListener(e -> {
            gridPanel.setMode(GridPanel.EditMode.GOAL);
            modeLabel.setText("Mode: Set Goal");
        });

        wallButton.addActionListener(e -> {
            gridPanel.setMode(GridPanel.EditMode.WALL);
            modeLabel.setText("Mode: Draw Walls");
        });

        clearWallsButton.addActionListener(e -> {
            gridPanel.clearWalls();
            resultLabel.setText("Walls cleared.");
        });

        randomWallsButton.addActionListener(e -> {
            gridPanel.randomizeWalls(0.25, System.nanoTime());
            resultLabel.setText("Random walls generated.");
        });

        JPanel editControls = new JPanel(
                new FlowLayout(FlowLayout.CENTER, 10, 5)
        );

        editControls.add(startButton);
        editControls.add(goalButton);
        editControls.add(wallButton);
        editControls.add(clearWallsButton);
        editControls.add(randomWallsButton);
        editControls.add(modeLabel);

        requestsSpinner = new JSpinner(
                new SpinnerNumberModel(10, 1, 1000, 1)
        );

        int maxThreads = Math.max(
                2,
                Runtime.getRuntime().availableProcessors() * 2
        );

        threadsSpinner = new JSpinner(
                new SpinnerNumberModel(
                        Math.min(4, maxThreads),
                        1,
                        maxThreads,
                        1
                )
        );

        algorithmSelector = new JComboBox<>(new String[]{"BFS", "Dijkstra"});

        algorithmSelector.addActionListener(e ->
                gridPanel.setWeights(
                        "Dijkstra".equals(algorithmSelector.getSelectedItem())
                                ? weights
                                : null
                )
        );

        JPanel algorithmPanel = new JPanel();
        algorithmPanel.add(new JLabel("Algorithm:"));
        algorithmPanel.add(algorithmSelector);

        sequentialButton = new JButton("Run Sequential");
        parallelButton = new JButton("Run Parallel");
        compareButton = new JButton("Compare Both");
        clearPathButton = new JButton("Clear Path");

        JPanel executionControls = new JPanel(
                new FlowLayout(FlowLayout.CENTER, 10, 8)
        );

        executionControls.add(new JLabel("Requests:"));
        executionControls.add(requestsSpinner);
        executionControls.add(new JLabel("Threads:"));
        executionControls.add(threadsSpinner);
        executionControls.add(algorithmPanel);
        executionControls.add(sequentialButton);
        executionControls.add(parallelButton);
        executionControls.add(compareButton);
        executionControls.add(clearPathButton);

        clearPathButton.addActionListener(e -> {
            gridPanel.clearPath();
            resultLabel.setText("Path cleared.");
        });

        sequentialButton.addActionListener(e -> runBatch("SEQUENTIAL"));
        parallelButton.addActionListener(e -> runBatch("PARALLEL"));
        compareButton.addActionListener(e -> runBatch("COMPARE"));

        JPanel header = new JPanel(new BorderLayout(5, 5));

        header.add(title, BorderLayout.NORTH);
        header.add(subtitle, BorderLayout.CENTER);

        JPanel controlContainer = new JPanel(new GridLayout(2, 1));

        controlContainer.add(editControls);
        controlContainer.add(executionControls);

        header.add(controlContainer, BorderLayout.SOUTH);

        resultLabel = new JLabel(
                "Ready! Create your maze and choose an execution mode.",
                SwingConstants.CENTER
        );
        resultLabel.setFont(new Font("Arial", Font.PLAIN, 14));

        JPanel footer = new JPanel(new BorderLayout());

        footer.setBorder(
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        );

        JPanel legend = new JPanel(
                new FlowLayout(FlowLayout.CENTER, 20, 5)
        );

        legend.add(createLegend("Start", new Color(34, 139, 94)));
        legend.add(createLegend("Goal", new Color(37, 99, 180)));
        legend.add(createLegend("Path", new Color(180, 230, 190)));
        legend.add(createLegend("Wall", new Color(55, 65, 81)));

        footer.add(legend, BorderLayout.NORTH);
        footer.add(resultLabel, BorderLayout.CENTER);

        frame.add(header, BorderLayout.NORTH);
        JScrollPane scrollPane = new JScrollPane(gridPanel);
        scrollPane.getVerticalScrollBar().setUnitIncrement(24);
        scrollPane.getHorizontalScrollBar().setUnitIncrement(24);
        frame.add(scrollPane, BorderLayout.CENTER);
        frame.add(footer, BorderLayout.SOUTH);

        frame.setVisible(true);
    }

    private static int[][] generateWeights(Grid grid) {
        int rows = grid.getRows();
        int cols = grid.getCols();
        int[][] w = new int[rows][cols];
        java.util.Random random = new java.util.Random(SEED);

        for (int r = 0; r < rows; r++)
            for (int c = 0; c < cols; c++)
                w[r][c] = random.nextInt(9) + 1;

        return w;
    }

    private static void setRunning(boolean running) {
        boolean enabled = !running;
        JComponent[] components = {
                startButton, goalButton, wallButton,
                clearWallsButton, randomWallsButton,
                sequentialButton, parallelButton, compareButton,
                clearPathButton,
                requestsSpinner, threadsSpinner, algorithmSelector
        };

        for (JComponent c : components)
            c.setEnabled(enabled);

        gridPanel.setEditingEnabled(enabled);
    }

    private static void runBatch(String mode) {
        final int requestCount = (int) requestsSpinner.getValue();
        final int threadCount = (int) threadsSpinner.getValue();
        final String selectedAlgorithm = (String) algorithmSelector.getSelectedItem();
        final boolean useDijkstra = "Dijkstra".equals(selectedAlgorithm);

        final PathFinder pathFinder;
        final List<PathRequest> requests = new ArrayList<>();

        try {
            Grid currentGrid = gridPanel.getGrid();

            Cell start = gridPanel.getStart();
            Cell goal = gridPanel.getGoal();

            int walkableCount = 0;

            for (int r = 0; r < currentGrid.getRows(); r++) {
                for (int c = 0; c < currentGrid.getCols(); c++)
                    if (currentGrid.isWalkable(new Cell(r, c))) walkableCount++;
            }

            if (requestCount > 1 && walkableCount < 2) {
                JOptionPane.showMessageDialog(
                        frame,
                        "At least two walkable cells are required.",
                        "Invalid Grid",
                        JOptionPane.WARNING_MESSAGE
                );
                return;
            }

            pathFinder = useDijkstra ? new Dijkstra(weights) : new BFS();

            requests.add(new PathRequest(currentGrid, start, goal));

            if (requestCount > 1) {
                requests.addAll(
                        PathRequestGenerator.generateRandomRequests(
                                currentGrid,
                                requestCount - 1,
                                SEED
                        )
                );
            }
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(
                    frame,
                    String.valueOf(ex.getMessage()),
                    "Pathfinding Error",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        setRunning(true);

        resultLabel.setText(
                "Processing " + requestCount +
                        " requests using " + selectedAlgorithm + "..."
        );

        SwingWorker<RunSummary, Void> worker = new SwingWorker<RunSummary, Void>() {

            @Override
            protected RunSummary doInBackground() {
                RunSummary summary = new RunSummary();

                boolean runSequential = mode.equals("SEQUENTIAL") || mode.equals("COMPARE");
                boolean runParallel = mode.equals("PARALLEL") || mode.equals("COMPARE");

                List<PathRequest> warmUp = requests.subList(0, Math.min(requests.size(), 50));

                for (int i = 0; i < 3; i++) {
                    if (runSequential)
                        new SequentialPath(pathFinder).runAll(warmUp);
                    if (runParallel)
                        new ParallelPathfindingEngine(pathFinder, threadCount).runAll(warmUp);
                }

                if (runSequential) {
                    SequentialPath sequential = new SequentialPath(pathFinder);
                    summary.sequentialResults = sequential.runAll(requests);
                    summary.sequentialTime = sequential.getLastRunTimeMillis();
                }
                if (runParallel) {
                    ParallelPathfindingEngine parallel = new ParallelPathfindingEngine(pathFinder, threadCount);
                    summary.parallelResults = parallel.runAll(requests);
                    summary.parallelTime = parallel.getLastRunTimeMillis();
                }

                return summary;
            }

            @Override
            protected void done() {
                try {
                    RunSummary summary = get();

                    List<Path> displayedResults =
                            mode.equals("SEQUENTIAL")
                                    ? summary.sequentialResults
                                    : summary.parallelResults;

                    Path firstPath = displayedResults.get(0);

                    gridPanel.setPath(firstPath);

                    int foundCount = 0;

                    for (Path path : displayedResults)
                        if (path.isFound())
                            foundCount++;

                    String firstLine = firstPathLine(firstPath, useDijkstra);
                    String message;

                    if (mode.equals("SEQUENTIAL")) {
                        message = String.format(
                                "<html><b>SEQUENTIAL RESULTS</b><br>" +
                                        "Algorithm: %s<br>" +
                                        "Requests: %d | Found: %d<br>" +
                                        "Execution Time: %.3f ms<br>" +
                                        "%s</html>",
                                selectedAlgorithm,
                                requestCount,
                                foundCount,
                                summary.sequentialTime,
                                firstLine
                        );
                    } else if (mode.equals("PARALLEL")) {
                        message = String.format(
                                "<html><b>PARALLEL RESULTS</b><br>" +
                                        "Algorithm: %s<br>" +
                                        "Requests: %d | Threads: %d | Found: %d<br>" +
                                        "Execution Time: %.3f ms<br>" +
                                        "%s</html>",
                                selectedAlgorithm,
                                requestCount,
                                threadCount,
                                foundCount,
                                summary.parallelTime,
                                firstLine
                        );
                    } else {
                        boolean same = sameResults(
                                summary.sequentialResults,
                                summary.parallelResults
                        );

                        double speedup =
                                summary.parallelTime > 0
                                        ? summary.sequentialTime / summary.parallelTime
                                        : 0;

                        String faster = speedup > 1.05
                                ? "Parallel is faster"
                                : speedup < 0.95
                                ? "Sequential is faster"
                                : "Similar execution time";

                        message = String.format(
                                "<html><b>PERFORMANCE COMPARISON</b><br>" +
                                        "Algorithm: %s<br>" +
                                        "Requests: %d | Threads: %d<br>" +
                                        "Sequential: %.3f ms<br>" +
                                        "Parallel: %.3f ms<br>" +
                                        "Speedup: %.2fx<br>" +
                                        "%s<br>" +
                                        "Results Match: %s<br>" +
                                        "Found Paths: %d / %d<br>" +
                                        "%s</html>",
                                selectedAlgorithm,
                                requestCount,
                                threadCount,
                                summary.sequentialTime,
                                summary.parallelTime,
                                speedup,
                                faster,
                                same ? "Yes" : "No",
                                foundCount,
                                requestCount,
                                firstLine
                        );
                    }

                    resultLabel.setText(message);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    JOptionPane.showMessageDialog(
                            frame,
                            "Execution was interrupted."
                    );

                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    String text = cause.getMessage() != null
                            ? cause.getMessage()
                            : cause.toString();

                    JOptionPane.showMessageDialog(
                            frame,
                            text,
                            "Execution Error",
                            JOptionPane.ERROR_MESSAGE
                    );
                    resultLabel.setText("Execution failed.");
                } finally {
                    setRunning(false);
                }
            }
        };
        worker.execute();
    }

    private static String firstPathLine(Path path, boolean useDijkstra) {
        if (!path.isFound())
            return "First request (Start to Goal): <b>no path found</b>";

        String line = "First Path Length: " + path.getLength() + " cells";

        if (useDijkstra)
            line += " | Total Cost: " + pathCost(path);

        return line;
    }

    private static int pathCost(Path path) {
        List<Cell> cells = path.getCells();
        int total = 0;

        for (int i = 1; i < cells.size(); i++) {
            Cell cell = cells.get(i);
            total += weights[cell.getRow()][cell.getCol()];
        }

        return total;
    }

    private static boolean sameResults(List<Path> first, List<Path> second) {
        if (first.size() != second.size()) return false;
        for (int i = 0; i < first.size(); i++)
            if (!first.get(i).getCells().equals(second.get(i).getCells())) return false;
        return true;
    }

    private static JPanel createLegend(String text, Color color) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        JPanel colorBox = new JPanel();
        colorBox.setBackground(color);
        colorBox.setPreferredSize(new Dimension(18, 18));
        colorBox.setBorder(BorderFactory.createLineBorder(Color.GRAY));
        panel.add(colorBox);
        panel.add(new JLabel(text));
        return panel;
    }

    private static class RunSummary {
        List<Path> sequentialResults;
        List<Path> parallelResults;
        double sequentialTime;
        double parallelTime;
    }
}