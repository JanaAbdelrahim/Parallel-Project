package pathfinding;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class GridPanel extends JPanel implements Scrollable {
    public enum EditMode {START, GOAL, WALL}

    private static final Color WALKABLE_COLOR = Color.WHITE;
    private static final Color WALL_COLOR = new Color(55, 65, 81);
    private static final Color START_COLOR = new Color(34, 139, 94);
    private static final Color GOAL_COLOR = new Color(37, 99, 180);
    private static final Color PATH_COLOR = new Color(180, 230, 190);
    private static final Color GRID_LINE_COLOR = new Color(190, 190, 190);
    private static final Font LABEL_FONT = new Font("Arial", Font.BOLD, 16);

    private final boolean[][] walkable;
    private final int rows;
    private final int cols;
    private final boolean fitToWindow;

    private Cell start;
    private Cell goal;
    private EditMode mode = EditMode.WALL;
    private Path currentPath;
    private int[][] weights;

    private boolean editingEnabled = true;
    private boolean dragging = false;
    private boolean makeWall = true;

    public GridPanel(Grid grid, Cell start, Cell goal) {
        this.rows = grid.getRows();
        this.cols = grid.getCols();
        this.start = start;
        this.goal = goal;

        walkable = new boolean[rows][cols];

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++)
                walkable[r][c] = grid.isWalkable(new Cell(r, c));
        }

        setBackground(new Color(235, 238, 242));
        fitToWindow = Math.max(rows, cols) <= 20;

        if (fitToWindow) {
            setPreferredSize(new Dimension(650, 550));
        } else {
            int cellPx = 24;
            setPreferredSize(new Dimension(cols * cellPx, rows * cellPx));
        }

        MouseAdapter mouseHandler = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                handlePress(e.getX(), e.getY());
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                handleDrag(e.getX(), e.getY());
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                dragging = false;
            }
        };

        addMouseListener(mouseHandler);
        addMouseMotionListener(mouseHandler);
    }

    public void setMode(EditMode mode) {
        this.mode = mode;
    }

    public void setEditingEnabled(boolean enabled) {
        this.editingEnabled = enabled;
        if (!enabled) dragging = false;
    }

    private Cell cellAt(int x, int y) {
        int w = getWidth();
        int h = getHeight();

        if (w <= 0 || h <= 0) return null;
        if (x < 0 || y < 0 || x >= w || y >= h) return null;

        int col = x * cols / w;
        int row = y * rows / h;

        return new Cell(row, col);
    }

    private boolean isStartOrGoal(int row, int col) {
        Cell c = new Cell(row, col);
        return c.equals(start) || c.equals(goal);
    }

    private void handlePress(int x, int y) {
        if (!editingEnabled) return;

        Cell clicked = cellAt(x, y);
        if (clicked == null) return;

        int row = clicked.getRow();
        int col = clicked.getCol();

        if (mode == EditMode.START) {
            if (walkable[row][col] && !clicked.equals(goal)) {
                start = clicked;
                currentPath = null;
                repaint();
            }
        } else if (mode == EditMode.GOAL) {
            if (walkable[row][col] && !clicked.equals(start)) {
                goal = clicked;
                currentPath = null;
                repaint();
            }
        } else {
            if (isStartOrGoal(row, col)) {
                dragging = false;
                return;
            }
            makeWall = walkable[row][col];
            dragging = true;
            applyWall(row, col);
        }
    }

    private void handleDrag(int x, int y) {
        if (!editingEnabled || !dragging || mode != EditMode.WALL) return;

        Cell cell = cellAt(x, y);
        if (cell == null) return;

        applyWall(cell.getRow(), cell.getCol());
    }

    private void applyWall(int row, int col) {
        if (isStartOrGoal(row, col)) return;

        boolean newWalkable = !makeWall;

        if (walkable[row][col] != newWalkable) {
            walkable[row][col] = newWalkable;
            currentPath = null;
            repaint();
        }
    }

    public void clearWalls() {
        for (int r = 0; r < rows; r++)
            for (int c = 0; c < cols; c++)
                walkable[r][c] = true;

        currentPath = null;
        repaint();
    }

    public void setWeights(int[][] weights) {
        this.weights = weights;
        repaint();
    }

    public void randomizeWalls(double density, long seed) {
        java.util.Random random = new java.util.Random(seed);

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (isStartOrGoal(r, c)) {
                    walkable[r][c] = true;
                } else {
                    walkable[r][c] = random.nextDouble() >= density;
                }
            }
        }

        currentPath = null;
        repaint();
    }

    public Grid getGrid() {
        boolean[][] map = new boolean[rows][cols];

        for (int r = 0; r < rows; r++)
            map[r] = walkable[r].clone();

        Grid newGrid = new Grid(map);

        newGrid.setStart(start);
        newGrid.setGoal(goal);

        return newGrid;
    }

    public Cell getStart() {
        return start;
    }

    public Cell getGoal() {
        return goal;
    }

    public void setPath(Path path) {
        this.currentPath = path;
        repaint();
    }

    public void clearPath() {
        this.currentPath = null;
        repaint();
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
        return 24;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
        return orientation == SwingConstants.HORIZONTAL
                ? visibleRect.width
                : visibleRect.height;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return fitToWindow;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return fitToWindow;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        Set<Cell> pathCells = currentPath != null
                ? new HashSet<>(currentPath.getCells())
                : Collections.<Cell>emptySet();

        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                Cell current = new Cell(row, col);

                int x1 = col * w / cols;
                int x2 = (col + 1) * w / cols;
                int y1 = row * h / rows;
                int y2 = (row + 1) * h / rows;

                int cellWidth = x2 - x1;
                int cellHeight = y2 - y1;

                boolean isStart = current.equals(start);
                boolean isGoal = current.equals(goal);
                boolean onPath = pathCells.contains(current);

                if (isStart)
                    g2.setColor(START_COLOR);
                else if (isGoal)
                    g2.setColor(GOAL_COLOR);
                else if (onPath)
                    g2.setColor(PATH_COLOR);
                else if (walkable[row][col])
                    g2.setColor(WALKABLE_COLOR);
                else
                    g2.setColor(WALL_COLOR);

                g2.fillRect(x1, y1, cellWidth, cellHeight);

                if (cellWidth >= 3 && cellHeight >= 3) {
                    g2.setColor(GRID_LINE_COLOR);
                    g2.drawRect(x1, y1, cellWidth, cellHeight);
                }

                if (weights != null && walkable[row][col] && !isStart && !isGoal
                        && cellWidth >= 14 && cellHeight >= 14) {
                    g2.setColor(new Color(60, 60, 60));
                    g2.setFont(new Font("Arial", Font.PLAIN, Math.min(12, cellHeight - 6)));

                    String text = String.valueOf(weights[row][col]);
                    FontMetrics fm = g2.getFontMetrics();

                    int textX = x1 + (cellWidth - fm.stringWidth(text)) / 2;
                    int textY = y1 + (cellHeight + fm.getAscent() - fm.getDescent()) / 2;

                    g2.drawString(text, textX, textY);
                }

                if ((isStart || isGoal) && cellHeight >= 12) {
                    g2.setColor(Color.WHITE);
                    g2.setFont(LABEL_FONT.deriveFont((float) Math.min(16, cellHeight - 4)));

                    String label = isStart ? "S" : "G";
                    FontMetrics fm = g2.getFontMetrics();

                    int textX = x1 + (cellWidth - fm.stringWidth(label)) / 2;
                    int textY = y1 + (cellHeight + fm.getAscent() - fm.getDescent()) / 2;

                    g2.drawString(label, textX, textY);
                }
            }
        }
        g2.dispose();
    }
}