package ai.methodology;

import java.util.*;

/**
 * Unified Sokoban Puzzle Solver using A* Search Algorithm
 * Complete implementation with integrated solver engine and main execution
 */
public class SokobanPuzzleSolver {

    // ========== PUZZLE CONFIGURATIONS ==========

    private static final String[] PUZZLE_A = {
            "■■■■■■■■■■",
            "■□□□□□□□□■",
            "■□■■□■■□□■",
            "■□$□T□$□□■",
            "■□■□@□■□□■",
            "■□$□T□$□□■",
            "■□■■□■■□□■",
            "■□□T□□T□□■",
            "■□□□□□□□□■",
            "■■■■■■■■■■"
    };

    private static final String[] PUZZLE_B = {
            "■■■■■■■■■■",
            "■T□■□□■□T■",
            "■□■$□□$■□■",
            "■□■□□□□■□■",
            "■□□□@□□□□■",
            "■□■□□□□■□■",
            "■□■$□□$■□■",
            "■T□■□□■□T■",
            "■□□□□□□□□■",
            "■■■■■■■■■■"
    };

    // ========== MAIN EXECUTION ==========

    public static void main(String[] args) {
        displayHeader();

        SolutionResult result1 = solvePuzzle("PUZZLE_A", PUZZLE_A, 1);
        System.out.println();

        SolutionResult result2 = solvePuzzle("PUZZLE_B", PUZZLE_B, 2);
        System.out.println();

        displayComparisonSummary(result1, result2);
    }

    private static void displayHeader() {
        System.out.println("╔════════════════════════════════════════════════════╗");
        System.out.println("║     SOKOBAN A* PATHFINDING SOLVER v2.0            ║");
        System.out.println("║     Advanced Box-Pushing Puzzle Resolution         ║");
        System.out.println("╚════════════════════════════════════════════════════╝");
        System.out.println();
    }

    private static SolutionResult solvePuzzle(String name, String[] puzzle, int index) {
        System.out.println("┌─────────────────────────────────────────────────┐");
        System.out.println("│ ANALYZING: " + name + " (Configuration #" + index + ")");
        System.out.println("└─────────────────────────────────────────────────┘");
        System.out.println();

        System.out.println(">> Initial Configuration:");
        displayGrid(puzzle);
        System.out.println();

        System.out.println(">> Initiating A* Search Algorithm...");
        SearchEngine engine = new SearchEngine(puzzle);

        return new SolutionResult(name, engine);
    }

    private static void displayGrid(String[] grid) {
        for (String line : grid) {
            System.out.println("   " + line);
        }
    }

    private static void displayComparisonSummary(SolutionResult r1, SolutionResult r2) {
        System.out.println("╔════════════════════════════════════════════════════╗");
        System.out.println("║              COMPARATIVE ANALYSIS                  ║");
        System.out.println("╚════════════════════════════════════════════════════╝");
        System.out.println();

        System.out.println("┌─────────────────┬──────────────┬──────────────┐");
        System.out.println("│    Metric       │   " + r1.name + "  │   " + r2.name + "  │");
        System.out.println("├─────────────────┼──────────────┼──────────────┤");
        System.out.printf("│ Push Count      │     %4d     │     %4d     │%n", r1.pushes, r2.pushes);
        System.out.printf("│ Execution (ms)  │     %4d     │     %4d     │%n", r1.duration, r2.duration);
        System.out.printf("│ Nodes Visited   │   %6d   │   %6d   │%n", r1.exploredNodes, r2.exploredNodes);
        System.out.printf("│ Path Length     │     %4d     │     %4d     │%n", r1.pathLength, r2.pathLength);
        System.out.println("└─────────────────┴──────────────┴──────────────┘");

        System.out.println();
        int winner = r1.pushes < r2.pushes ? 1 : (r1.pushes > r2.pushes ? 2 : 0);
        if (winner == 1) {
            System.out.println("★ " + r1.name + " achieved optimal solution with fewer pushes!");
        } else if (winner == 2) {
            System.out.println("★ " + r2.name + " achieved optimal solution with fewer pushes!");
        } else {
            System.out.println("★ Both puzzles required equal number of pushes!");
        }
    }

    // ========== SOLUTION RESULT WRAPPER ==========

    static class SolutionResult {
        String name;
        int pushes;
        long duration;
        int exploredNodes;
        int pathLength;

        SolutionResult(String name, SearchEngine engine) {
            this.name = name;
            this.pushes = engine.getPushCount();
            this.duration = engine.getExecutionTime();
            this.exploredNodes = engine.getNodesVisited();
            this.pathLength = engine.getPathLength();
        }
    }

    // ========== GAME STATE REPRESENTATION ==========

    static class GameState {
        char[][] board;
        int costReal;
        int costEstimated;
        GameState predecessor;
        String direction;

        int playerCol, playerRow;
        List<int[]> boxPositions;

        GameState(char[][] board, int costReal, int costEstimated, GameState predecessor, String direction) {
            this.board = cloneBoard(board);
            this.costReal = costReal;
            this.costEstimated = costEstimated;
            this.predecessor = predecessor;
            this.direction = direction;
            locateEntities();
        }

        private void locateEntities() {
            boxPositions = new ArrayList<>();
            for (int r = 0; r < board.length; r++) {
                for (int c = 0; c < board[r].length; c++) {
                    char cell = board[r][c];
                    if (cell == '@' || cell == '+') {
                        playerCol = c;
                        playerRow = r;
                    }
                    if (cell == '$' || cell == '*') {
                        boxPositions.add(new int[]{c, r});
                    }
                }
            }
        }

        boolean isSolutionState() {
            for (int[] box : boxPositions) {
                if (board[box[1]][box[0]] != '*') {
                    return false;
                }
            }
            return boxPositions.size() > 0;
        }

        int calculateHeuristic(List<int[]> goalSpots) {
            if (boxPositions.isEmpty() || goalSpots.isEmpty()) return 0;
            if (detectDeadlockPattern()) return Integer.MAX_VALUE;
            return optimalBoxToGoalDistance(goalSpots) + distancePlayerToNearestBox();
        }

        private boolean detectDeadlockPattern() {
            for (int[] box : boxPositions) {
                int c = box[0];
                int r = box[1];
                if (board[r][c] == '*') continue;
                if (isTrappedInCorner(c, r)) return true;
            }
            return false;
        }

        private boolean isTrappedInCorner(int c, int r) {
            boolean leftWall = isObstacle(c - 1, r);
            boolean rightWall = isObstacle(c + 1, r);
            boolean topWall = isObstacle(c, r - 1);
            boolean bottomWall = isObstacle(c, r + 1);

            if (leftWall && topWall) return isBlocking(c + 1, r) && isBlocking(c, r + 1);
            if (rightWall && topWall) return isBlocking(c - 1, r) && isBlocking(c, r + 1);
            if (leftWall && bottomWall) return isBlocking(c + 1, r) && isBlocking(c, r - 1);
            if (rightWall && bottomWall) return isBlocking(c - 1, r) && isBlocking(c, r - 1);
            return false;
        }

        private boolean isObstacle(int c, int r) {
            if (r < 0 || r >= board.length || c < 0 || c >= board[r].length) return true;
            return board[r][c] == '■';
        }

        private boolean isBlocking(int c, int r) {
            if (r < 0 || r >= board.length || c < 0 || c >= board[r].length) return true;
            char cell = board[r][c];
            return cell == '■' || cell == '$' || cell == '*';
        }

        private int optimalBoxToGoalDistance(List<int[]> goalSpots) {
            int n = boxPositions.size();
            if (n == 0) return 0;
            return computeOptimalMatching(goalSpots, new boolean[goalSpots.size()], 0, 0);
        }

        private int computeOptimalMatching(List<int[]> goalSpots, boolean[] assigned, int boxIdx, int accumulatedCost) {
            if (boxIdx >= boxPositions.size()) return accumulatedCost;

            int bestCost = Integer.MAX_VALUE;
            int[] box = boxPositions.get(boxIdx);

            for (int i = 0; i < goalSpots.size(); i++) {
                if (assigned[i]) continue;

                int[] goal = goalSpots.get(i);
                int manhattan = Math.abs(box[0] - goal[0]) + Math.abs(box[1] - goal[1]);

                assigned[i] = true;
                int totalCost = computeOptimalMatching(goalSpots, assigned, boxIdx + 1, accumulatedCost + manhattan);
                assigned[i] = false;

                bestCost = Math.min(bestCost, totalCost);
            }
            return bestCost;
        }

        private int distancePlayerToNearestBox() {
            if (boxPositions.isEmpty()) return 0;
            int closest = Integer.MAX_VALUE;
            for (int[] box : boxPositions) {
                int distance = Math.abs(playerCol - box[0]) + Math.abs(playerRow - box[1]);
                closest = Math.min(closest, distance);
            }
            return closest;
        }

        List<GameState> generateSuccessors() {
            List<GameState> successors = new ArrayList<>();
            int[] deltaCol = {0, 0, -1, 1};
            int[] deltaRow = {-1, 1, 0, 0};
            String[] moves = {"U", "D", "L", "R"};

            for (int i = 0; i < 4; i++) {
                GameState next = attemptMove(deltaCol[i], deltaRow[i], moves[i]);
                if (next != null) successors.add(next);
            }
            return successors;
        }

        private GameState attemptMove(int dc, int dr, String moveDir) {
            int targetCol = playerCol + dc;
            int targetRow = playerRow + dr;

            if (targetRow < 0 || targetRow >= board.length || targetCol < 0 || targetCol >= board[targetRow].length) {
                return null;
            }

            char targetCell = board[targetRow][targetCol];

            if (targetCell == '■') return null;

            if (targetCell == '$' || targetCell == '*') {
                int boxNewCol = targetCol + dc;
                int boxNewRow = targetRow + dr;

                if (boxNewRow < 0 || boxNewRow >= board.length || boxNewCol < 0 || boxNewCol >= board[boxNewRow].length) {
                    return null;
                }

                char destination = board[boxNewRow][boxNewCol];
                if (destination != '□' && destination != 'T') return null;

                return buildPushState(targetCol, targetRow, boxNewCol, boxNewRow, dc, dr, moveDir);
            }

            if (targetCell == '□' || targetCell == 'T') {
                return buildWalkState(targetCol, targetRow, moveDir);
            }

            return null;
        }

        private GameState buildWalkState(int newCol, int newRow, String moveDir) {
            char[][] newBoard = cloneBoard(board);

            char currentCell = board[playerRow][playerCol];
            if (currentCell == '@') {
                newBoard[playerRow][playerCol] = '□';
            } else if (currentCell == '+') {
                newBoard[playerRow][playerCol] = 'T';
            }

            char targetCell = board[newRow][newCol];
            if (targetCell == '□') {
                newBoard[newRow][newCol] = '@';
            } else if (targetCell == 'T') {
                newBoard[newRow][newCol] = '+';
            }

            return new GameState(newBoard, costReal, 0, this, moveDir);
        }

        private GameState buildPushState(int boxCol, int boxRow, int newBoxCol, int newBoxRow, int dc, int dr, String moveDir) {
            char[][] newBoard = cloneBoard(board);

            char currentCell = board[playerRow][playerCol];
            if (currentCell == '@') {
                newBoard[playerRow][playerCol] = '□';
            } else if (currentCell == '+') {
                newBoard[playerRow][playerCol] = 'T';
            }

            char boxCell = board[boxRow][boxCol];
            if (boxCell == '$') {
                newBoard[boxRow][boxCol] = '@';
            } else if (boxCell == '*') {
                newBoard[boxRow][boxCol] = '+';
            }

            char destCell = board[newBoxRow][newBoxCol];
            if (destCell == '□') {
                newBoard[newBoxRow][newBoxCol] = '$';
            } else if (destCell == 'T') {
                newBoard[newBoxRow][newBoxCol] = '*';
            }

            return new GameState(newBoard, costReal + 1, 0, this, moveDir);
        }

        private static char[][] cloneBoard(char[][] original) {
            char[][] copy = new char[original.length][];
            for (int i = 0; i < original.length; i++) {
                copy[i] = Arrays.copyOf(original[i], original[i].length);
            }
            return copy;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (!(obj instanceof GameState)) return false;
            GameState other = (GameState) obj;

            if (board.length != other.board.length) return false;
            for (int i = 0; i < board.length; i++) {
                if (!Arrays.equals(board[i], other.board[i])) return false;
            }
            return true;
        }

        @Override
        public int hashCode() {
            int hash = 0;
            for (int i = 0; i < board.length; i++) {
                hash = 31 * hash + Arrays.hashCode(board[i]);
            }
            return hash;
        }
    }

    // ========== A* SEARCH ENGINE ==========

    static class SearchEngine {
        private char[][] initialBoard;
        private GameState startingState;
        private List<int[]> goalLocations;
        private GameState finalState;
        private int visitedNodes;
        private long startTimestamp, endTimestamp;

        SearchEngine(String[] gridInput) {
            parseInputGrid(gridInput);
            identifyGoalPositions();
            startingState = new GameState(initialBoard, 0, 0, null, null);
            visitedNodes = 0;
            executeSearch();
        }

        private void parseInputGrid(String[] gridInput) {
            if (gridInput == null || gridInput.length == 0) {
                throw new IllegalArgumentException("Empty grid provided");
            }

            int height = gridInput.length;
            int width = 0;
            for (String line : gridInput) {
                if (line.length() > width) width = line.length();
            }

            initialBoard = new char[height][width];
            for (int i = 0; i < height; i++) {
                String line = gridInput[i];
                for (int j = 0; j < width; j++) {
                    initialBoard[i][j] = (j < line.length()) ? line.charAt(j) : '□';
                }
            }
        }

        private void identifyGoalPositions() {
            goalLocations = new ArrayList<>();
            for (int i = 0; i < initialBoard.length; i++) {
                for (int j = 0; j < initialBoard[i].length; j++) {
                    char c = initialBoard[i][j];
                    if (c == 'T' || c == '*' || c == '+') {
                        goalLocations.add(new int[]{j, i});
                    }
                }
            }
        }

        private void executeSearch() {
            startTimestamp = System.currentTimeMillis();

            PriorityQueue<GameState> frontier = new PriorityQueue<>(64, (a, b) -> {
                if (a.costEstimated != b.costEstimated) return Integer.compare(a.costEstimated, b.costEstimated);
                return Integer.compare(a.costReal, b.costReal);
            });

            Set<GameState> explored = new HashSet<>();
            Set<GameState> inFrontier = new HashSet<>();
            Map<GameState, Integer> bestKnownCost = new HashMap<>();

            int initialHeuristic = startingState.calculateHeuristic(goalLocations);
            startingState.costEstimated = initialHeuristic;
            frontier.add(startingState);
            inFrontier.add(startingState);
            bestKnownCost.put(startingState, 0);

            final int NODE_LIMIT = 500000;

            while (!frontier.isEmpty() && visitedNodes < NODE_LIMIT) {
                GameState current = frontier.poll();

                if (explored.contains(current)) continue;

                inFrontier.remove(current);
                explored.add(current);
                visitedNodes++;

                if (current.isSolutionState()) {
                    finalState = current;
                    break;
                }

                for (GameState successor : current.generateSuccessors()) {
                    if (explored.contains(successor)) continue;

                    int candidateCost = successor.costReal;
                    Integer knownCost = bestKnownCost.get(successor);

                    if (knownCost == null || candidateCost < knownCost) {
                        bestKnownCost.put(successor, candidateCost);
                        int heuristicValue = successor.calculateHeuristic(goalLocations);

                        if (heuristicValue == Integer.MAX_VALUE) continue;

                        successor.costEstimated = candidateCost + heuristicValue;

                        if (!inFrontier.contains(successor)) {
                            frontier.add(successor);
                            inFrontier.add(successor);
                        }
                    }
                }
            }

            endTimestamp = System.currentTimeMillis();
            displayResults();
        }

        private void displayResults() {
            if (finalState != null) {
                System.out.println(">> Solution Found!");
                System.out.println();
                presentSolution();
            } else {
                System.out.println(">> No Solution Exists");
                System.out.println();
            }
        }

        private void presentSolution() {
            List<String> movementSequence = new ArrayList<>();
            GameState current = finalState;

            while (current != null && current.direction != null) {
                movementSequence.add(0, current.direction);
                current = current.predecessor;
            }

            System.out.println("┌─────────────────────────────────────────────────┐");
            System.out.println("│              SOLUTION METRICS                   │");
            System.out.println("└─────────────────────────────────────────────────┘");
            System.out.println("   Total Box Pushes: " + finalState.costReal);
            System.out.println("   Total Movements: " + movementSequence.size());
            System.out.println("   Computation Time: " + (endTimestamp - startTimestamp) + " ms");
            System.out.println("   States Explored: " + visitedNodes);
            System.out.println();

            System.out.println(">> Solution Path Sequence:");
            System.out.print("   ");
            for (int i = 0; i < movementSequence.size(); i++) {
                System.out.print(movementSequence.get(i));
                if (i < movementSequence.size() - 1) {
                    System.out.print(" → ");
                    if ((i + 1) % 15 == 0) System.out.print("\n   ");
                }
            }
            System.out.println();
            System.out.println();

            System.out.println(">> Final Board Configuration:");
            for (char[] row : finalState.board) {
                System.out.println("   " + new String(row));
            }
            System.out.println();
        }

        int getPushCount() {
            return finalState != null ? finalState.costReal : 0;
        }

        long getExecutionTime() {
            return endTimestamp - startTimestamp;
        }

        int getNodesVisited() {
            return visitedNodes;
        }

        int getPathLength() {
            if (finalState == null) return 0;
            int length = 0;
            GameState current = finalState;
            while (current != null && current.direction != null) {
                length++;
                current = current.predecessor;
            }
            return length;
        }
    }
}