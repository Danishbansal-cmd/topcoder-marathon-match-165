import java.io.*;
import java.util.*;

public class Battleships {
  static int N, S, L;
  static double P;
  static int[] shipLengths;
  static char[][] userGrid;
  static boolean[][] knownShipsGrid;

  static final char Unseen = '~';
  static final char Hit = '*';
  static final char Killed = 'x';
  static final char Miss = '.';

  static class Point {
    int r, c;

    Point(int r, int c) {
      this.r = r;
      this.c = c;
    }
  }

  static class Scan {
    int r1, c1, r2, c2;
    int totalCount;

    Scan(int r1, int c1, int r2, int c2, int totalCount) {
      this.r1 = r1;
      this.c1 = c1;
      this.r2 = r2;
      this.c2 = c2;
      this.totalCount = totalCount;
    }
  }

  static class Block {
    int r1, c1, r2, c2;
    boolean scanned = false;

    Block(int r1, int c1, int r2, int c2) {
      this.r1 = r1;
      this.c1 = c1;
      this.r2 = r2;
      this.c2 = c2;
    }
  }

  static List<Scan> scansList = new ArrayList<>();
  static List<Block> blocks = new ArrayList<>();

  static void log(String msg) {
    try (PrintWriter out = new PrintWriter(new FileWriter("game.log", true))) {
      out.println(msg);
    } catch (Exception e) {
    }
  }

  public static void main(String[] args) throws Exception {
    new File("game.log").delete();
    log("Started Battleships player");

    BufferedReader in = new BufferedReader(new InputStreamReader(System.in));

    N = Integer.parseInt(in.readLine());
    S = Integer.parseInt(in.readLine());
    L = Integer.parseInt(in.readLine());
    P = Double.parseDouble(in.readLine());
    log("Read parameters: N=" + N + ", S=" + S + ", L=" + L + ", P=" + P);

    shipLengths = new int[L + 1];
    for (int i = 1; i <= L; i++) {
      shipLengths[i] = Integer.parseInt(in.readLine());
      log("shipLengths[" + i + "] = " + shipLengths[i]);
    }

    userGrid = new char[N][N];
    knownShipsGrid = new boolean[N][N];
    for (int r = 0; r < N; r++) {
      Arrays.fill(userGrid[r], Unseen);
    }

    int B = 4;
    if (P >= 0.7) {
      B = 0;
    } else if (P >= 0.4) {
      B = Math.min(4, N);
    } else if (P >= 0.2) {
      B = Math.min(4, N);
    } else {
      B = Math.min(3, N);
    }
    log("Block size B=" + B);

    if (B > 0) {
      for (int r = 0; r < N; r += B) {
        for (int c = 0; c < N; c += B) {
          blocks.add(new Block(r, c, Math.min(r + B - 1, N - 1), Math.min(c + B - 1, N - 1)));
        }
      }
    }
    log("Generated " + blocks.size() + " blocks");

    Point probeCell = null;
    Point pendingKillShot = null;

    int alive = S;
    while (alive > 0) {
      log("Loop start. Ships alive=" + alive);
      List<Point> activeHits = new ArrayList<>();
      for (int r = 0; r < N; r++) {
        for (int c = 0; c < N; c++) {
          if (userGrid[r][c] == Hit) {
            activeHits.add(new Point(r, c));
          }
        }
      }
      log("Active hits count: " + activeHits.size());

      boolean didAction = false;
      if (activeHits.isEmpty() && B > 0 && probeCell == null) {
        Block bestBlock = null;
        double maxWeight = -1;
        int[][] baseWeights = getBaseWeights();
        log("Base weights:");
        for (int r = 0; r < N; r++) {
          StringBuilder sb = new StringBuilder();
          for (int c = 0; c < N; c++) {
            sb.append(String.format("%3d ", baseWeights[r][c]));
          }
          log(sb.toString());
        }

        for (Block b : blocks) {
          if (b.scanned)
            continue;
          double weight = 0;
          for (int r = b.r1; r <= b.r2; r++) {
            for (int c = b.c1; c <= b.c2; c++) {
              if (userGrid[r][c] == Unseen) {
                weight += baseWeights[r][c];
              }
            }
          }
          if (weight > maxWeight) {
            maxWeight = weight;
            bestBlock = b;
          }
        }

        if (bestBlock != null && shouldScan(bestBlock)) {
          bestBlock.scanned = true;
          log("SCAN printed: " + bestBlock.r1 + " " + bestBlock.c1 + " " + bestBlock.r2 + " " + bestBlock.c2);
          System.out.println("SCAN " + bestBlock.r1 + " " + bestBlock.c1 + " " + bestBlock.r2 + " " + bestBlock.c2);
          System.out.flush();

          String countStr = in.readLine();
          log("SCAN read count string: " + countStr);
          if (countStr == null) {
            log("SCAN count string is null, terminating");
            break;
          }
          int count = Integer.parseInt(countStr);

          String elapsedStr = in.readLine();
          log("SCAN read elapsed string: " + elapsedStr);
          if (elapsedStr == null) {
            log("SCAN elapsed string is null, terminating");
            break;
          }
          int elapsed = Integer.parseInt(elapsedStr);

          scansList.add(new Scan(bestBlock.r1, bestBlock.c1, bestBlock.r2, bestBlock.c2, count));
          deduce();
          didAction = true;
        }
      }

      if (didAction)
        continue;

      Point shot = null;
      if (probeCell != null) {
        shot = probeCell;
        probeCell = null;
        log("Forcing probe shot at: " + shot.r + " " + shot.c);
      } else {
        shot = getNextShot(activeHits);
      }

      if (shot == null) {
        for (int r = 0; r < N; r++) {
          for (int c = 0; c < N; c++) {
            if (userGrid[r][c] == Unseen) {
              shot = new Point(r, c);
              break;
            }
          }
          if (shot != null)
            break;
        }
      }

      if (shot == null) {
        log("No shot target found, breaking loop");
        break;
      }

      log("SHOOT printed: " + shot.r + " " + shot.c);
      System.out.println("SHOOT " + shot.r + " " + shot.c);
      System.out.flush();

      String result = in.readLine();
      log("SHOOT read result: " + result);
      if (result == null) {
        log("SHOOT result is null, terminating");
        break;
      }

      String elapsedStr = in.readLine();
      log("SHOOT read elapsed string: " + elapsedStr);
      if (elapsedStr == null) {
        log("SHOOT elapsed string is null, terminating");
        break;
      }
      int elapsed = Integer.parseInt(elapsedStr);

      boolean wasProbe = (pendingKillShot != null);
      if (wasProbe) {
        Point pKill = pendingKillShot;
        pendingKillShot = null;
        if (result.equals("HIT") || result.equals("KILL")) {
          log("Probe was a HIT/KILL, resolving pending kill at " + pKill.r + "," + pKill.c + " with probeWasHit=true");
          processPendingKill(pKill.r, pKill.c, true);
        } else {
          log("Probe was a MISS, resolving pending kill at " + pKill.r + "," + pKill.c + " with probeWasHit=false");
          processPendingKill(pKill.r, pKill.c, false);
        }
      }

      if (result.equals("HIT")) {
        userGrid[shot.r][shot.c] = Hit;
        knownShipsGrid[shot.r][shot.c] = false;
      } else if (result.equals("KILL")) {
        alive--;
        userGrid[shot.r][shot.c] = Hit;

        Point pCell = getProbeCell(shot.r, shot.c);
        if (pCell != null) {
          log("Set pending probe at " + pCell.r + "," + pCell.c + " for kill at " + shot.r + "," + shot.c);
          probeCell = pCell;
          pendingKillShot = shot;
        } else {
          log("No probe needed, resolving kill at " + shot.r + "," + shot.c);
          processPendingKill(shot.r, shot.c, false);
        }
      } else { // MISS
        userGrid[shot.r][shot.c] = Miss;
        knownShipsGrid[shot.r][shot.c] = false;
      }

      deduce();
    }
  }

  static boolean shouldScan(Block b) {
    int area = (b.r2 - b.r1 + 1) * (b.c2 - b.c1 + 1);
    int unseen = 0;
    for (int r = b.r1; r <= b.r2; r++) {
      for (int c = b.c1; c <= b.c2; c++) {
        if (userGrid[r][c] == Unseen)
          unseen++;
      }
    }

    // Calculate dynamic empty space density
    int remainingShipCells = 0;
    for (int len = 1; len <= L; len++) {
        remainingShipCells += len * shipLengths[len];
    }
    
    int activeHitsCount = 0;
    int unseenCellsTotal = 0;
    for (int r = 0; r < N; r++) {
        for (int c = 0; c < N; c++) {
            if (userGrid[r][c] == Unseen) {
                unseenCellsTotal++;
            } else if (userGrid[r][c] == Hit) {
                activeHitsCount++;
            }
        }
    }
    
    int unseenShipCells = Math.max(0, remainingShipCells - activeHitsCount);
    
    double emptyDensity = 0.6;
    if (unseenCellsTotal > 0) {
        emptyDensity = 1.0 - (double) unseenShipCells / unseenCellsTotal;
        emptyDensity = Math.max(0.1, emptyDensity);
    }

    double scanCost = P * Math.log(N * N + 2 - area) / Math.log(2);
    return scanCost < unseen * emptyDensity;
  }

  static Point getProbeCell(int r, int c) {
    int c1 = c;
    while (c1 > 0 && userGrid[r][c1 - 1] == Hit)
      c1--;
    int c2 = c;
    while (c2 < N - 1 && userGrid[r][c2 + 1] == Hit)
      c2++;
    int len_H = c2 - c1 + 1;

    int r1 = r;
    while (r1 > 0 && userGrid[r1 - 1][c] == Hit)
      r1--;
    int r2 = r;
    while (r2 < N - 1 && userGrid[r2 + 1][c] == Hit)
      r2++;
    int len_V = r2 - r1 + 1;

    int dir = (len_H > len_V) ? 0 : 1;
    int K = (dir == 0) ? len_H : len_V;

    if (K <= 1)
      return null;

    boolean hasShorter = false;
    for (int len = 1; len < K; len++) {
      if (len <= L && shipLengths[len] > 0) {
        hasShorter = true;
        break;
      }
    }
    if (!hasShorter)
      return null;

    if (dir == 0) {
      int oppC = (c == c1) ? c2 : c1;
      int step = (c == c1) ? 1 : -1;
      int nextC = oppC + step;
      if (nextC >= 0 && nextC < N && userGrid[r][nextC] == Unseen) {
        return new Point(r, nextC);
      }
    } else {
      int oppR = (r == r1) ? r2 : r1;
      int step = (r == r1) ? 1 : -1;
      int nextR = oppR + step;
      if (nextR >= 0 && nextR < N && userGrid[nextR][c] == Unseen) {
        return new Point(nextR, c);
      }
    }

    return null;
  }

  static void processPendingKill(int r, int c, boolean probeWasHit) {
    int c1 = c;
    while (c1 > 0 && userGrid[r][c1 - 1] == Hit)
      c1--;
    int c2 = c;
    while (c2 < N - 1 && userGrid[r][c2 + 1] == Hit)
      c2++;
    int len_H = c2 - c1 + 1;

    int r1 = r;
    while (r1 > 0 && userGrid[r1 - 1][c] == Hit)
      r1--;
    int r2 = r;
    while (r2 < N - 1 && userGrid[r2 + 1][c] == Hit)
      r2++;
    int len_V = r2 - r1 + 1;

    int dir = (len_H > len_V) ? 0 : 1;
    int K = (dir == 0) ? len_H : len_V;

    int shipLen = K;
    if (probeWasHit) {
      shipLen = -1;
      for (int len = K - 1; len >= 1; len--) {
        if (len <= L && shipLengths[len] > 0) {
          shipLen = len;
          break;
        }
      }
      if (shipLen == -1) {
        shipLen = K - 1;
      }
    } else {
      shipLen = -1;
      for (int len = K; len >= 1; len--) {
        if (len <= L && shipLengths[len] > 0) {
          shipLen = len;
          break;
        }
      }
      if (shipLen == -1) {
        shipLen = K;
      }
    }

    if (dir == 0) {
      int step = (c2 >= c1 && c == c1) ? 1 : -1;
      for (int i = 0; i < shipLen; i++) {
        int col = c + i * step;
        userGrid[r][col] = Killed;
        knownShipsGrid[r][col] = false;
      }
    } else {
      int step = (r2 >= r1 && r == r1) ? 1 : -1;
      for (int i = 0; i < shipLen; i++) {
        int row = r + i * step;
        userGrid[row][c] = Killed;
        knownShipsGrid[row][c] = false;
      }
    }

    decrementShipLength(shipLen);
  }

  static void decrementShipLength(int shipLen) {
    if (shipLen <= L && shipLen >= 1 && shipLengths[shipLen] > 0) {
      shipLengths[shipLen]--;
    } else {
      int bestLen = -1;
      int minDist = 999;
      for (int len = 1; len <= L; len++) {
        if (shipLengths[len] > 0) {
          int dist = Math.abs(len - shipLen);
          if (dist < minDist) {
            minDist = dist;
            bestLen = len;
          }
        }
      }
      if (bestLen != -1) {
        shipLengths[bestLen]--;
      }
    }
  }

  static void deduce() {
    boolean changed = true;
    while (changed) {
      changed = false;

      // 1. Scan constraint deductions
      for (Scan scan : scansList) {
        int knownShipCells = 0;
        int knownEmptyCells = 0;
        List<Point> unseen = new ArrayList<>();

        int rMin = Math.min(scan.r1, scan.r2);
        int rMax = Math.max(scan.r1, scan.r2);
        int cMin = Math.min(scan.c1, scan.c2);
        int cMax = Math.max(scan.c1, scan.c2);

        for (int r = rMin; r <= rMax; r++) {
          for (int c = cMin; c <= cMax; c++) {
            if (userGrid[r][c] == Hit || userGrid[r][c] == Killed) {
              knownShipCells++;
            } else if (userGrid[r][c] == Miss) {
              knownEmptyCells++;
            } else {
              unseen.add(new Point(r, c));
            }
          }
        }

        int remainingShips = scan.totalCount - knownShipCells;
        if (remainingShips == 0 && !unseen.isEmpty()) {
          for (Point p : unseen) {
            userGrid[p.r][p.c] = Miss;
            knownShipsGrid[p.r][p.c] = false;
          }
          changed = true;
        } else if (unseen.size() == remainingShips && !unseen.isEmpty()) {
          for (Point p : unseen) {
            if (!knownShipsGrid[p.r][p.c]) {
              knownShipsGrid[p.r][p.c] = true;
              changed = true;
            }
          }
        }
      }

      // 2. Base weight zero-placement deductions
      int[][] baseWeights = getBaseWeights();
      for (int r = 0; r < N; r++) {
        for (int c = 0; c < N; c++) {
          if (userGrid[r][c] == Unseen && baseWeights[r][c] == 0) {
            userGrid[r][c] = Miss;
            knownShipsGrid[r][c] = false;
            changed = true;
          }
        }
      }

      // 3. Cleanup lone hits
      // If a cell is marked as 'Hit' but has no adjacent cells that are 'Unseen' (where the rest
      // of a ship could hide) or 'Hit' (part of the same unsunk ship), then it must be an isolated,
      // fully sunk ship. We clean it up by marking it as 'Killed'.
      // worked only for length of ships that are of 1
      for (int r = 0; r < N; r++) {
        for (int c = 0; c < N; c++) {
          if (userGrid[r][c] == Hit) {
            boolean hasUnseenOrHitNeighbor = false;
            int[] dr = { -1, 1, 0, 0 };
            int[] dc = { 0, 0, -1, 1 };
            for (int i = 0; i < 4; i++) {
              int nr = r + dr[i];
              int nc = c + dc[i];
              if (nr >= 0 && nr < N && nc >= 0 && nc < N) {
                char state = userGrid[nr][nc];
                // If any neighbor is Unseen or Hit, this is not an isolated hit cell
                if (state == Unseen || state == Hit) {
                  hasUnseenOrHitNeighbor = true;
                  break;
                }
              }
            }
            // If completely isolated (surrounded only by Miss, Killed, or board edges), mark as Killed
            if (!hasUnseenOrHitNeighbor) {
              userGrid[r][c] = Killed;
              knownShipsGrid[r][c] = false;
              changed = true;
            }
          }
        }
      }
    }
  }

  static int[][] getBaseWeights() {
    int[][] weights = new int[N][N];
    for (int len = 1; len <= L; len++) {
      int shipCount = shipLengths[len];
      if (shipCount == 0)
        continue;

      for (int r = 0; r < N; r++) {
        for (int c = 0; c <= N - len; c++) {
          boolean ok = true;
          for (int k = 0; k < len; k++) {
            char state = userGrid[r][c + k];
            if (state == Miss || state == Killed) {
              ok = false;
              break;
            }
          }
          if (ok) {
            for (int k = 0; k < len; k++) {
              weights[r][c + k] += shipCount;
            }
          }
        }
      }

      if (len > 1) {
        for (int r = 0; r <= N - len; r++) {
          for (int c = 0; c < N; c++) {
            boolean ok = true;
            for (int k = 0; k < len; k++) {
              char state = userGrid[r + k][c];
              if (state == Miss || state == Killed) {
                ok = false;
                break;
              }
            }
            if (ok) {
              for (int k = 0; k < len; k++) {
                weights[r + k][c] += shipCount;
              }
            }
          }
        }
      }
    }
    return weights;
  }

  static int[][] getTargetWeights(List<Point> activeHits) {
    int[][] weights = new int[N][N];
    int targetOrientation = getTargetOrientation(activeHits);

    for (int len = 1; len <= L; len++) {
      int shipCount = shipLengths[len];
      if (shipCount == 0)
        continue;

      if (targetOrientation == 0 || targetOrientation == -1) {
        for (int r = 0; r < N; r++) {
          for (int c = 0; c <= N - len; c++) {
            // Verify that this horizontal placement covers ALL currently active hits.
            // If any hit is in a different row or outside the column span, discard this candidate.
            boolean coversAll = true;
            for (Point hp : activeHits) {
              if (hp.r != r || hp.c < c || hp.c >= c + len) {
                coversAll = false;
                break;
              }
            }
            if (!coversAll)
              continue;

            // Verify if this placement is valid (no overlaps with Miss or Killed cells)
            boolean ok = true;
            for (int k = 0; k < len; k++) {
              char state = userGrid[r][c + k];
              if (state == Miss || state == Killed) {
                ok = false;
                break;
              }
            }
            // If valid, accumulate weights on the Unseen cells of this placement
            if (ok) {
              for (int k = 0; k < len; k++) {
                if (userGrid[r][c + k] == Unseen) {
                  weights[r][c + k] += shipCount;
                }
              }
            }
          }
        }
      }

      if (len > 1 && (targetOrientation == 1 || targetOrientation == -1)) {
        for (int r = 0; r <= N - len; r++) {
          for (int c = 0; c < N; c++) {
            // Verify that this vertical placement covers ALL currently active hits.
            // If any hit is in a different column or outside the row span, discard this candidate.
            boolean coversAll = true;
            for (Point hp : activeHits) {
              if (hp.c != c || hp.r < r || hp.r >= r + len) {
                coversAll = false;
                break;
              }
            }
            if (!coversAll)
              continue;

            // Verify if this placement is valid (no overlaps with Miss or Killed cells)
            boolean ok = true;
            for (int k = 0; k < len; k++) {
              char state = userGrid[r + k][c];
              if (state == Miss || state == Killed) {
                ok = false;
                break;
              }
            }
            // If valid, accumulate weights on the Unseen cells of this placement
            if (ok) {
              for (int k = 0; k < len; k++) {
                if (userGrid[r + k][c] == Unseen) {
                  weights[r + k][c] += shipCount;
                }
              }
            }
          }
        }
      }
    }

    /* if the weights are still 0, after going through all the scans 
     we haven't hit the right spot yet. 
     In this case, we should just fire at a random Unseen cell.
    */
    if (isAllZero(weights)) {
      for (int len = 1; len <= L; len++) {
        int shipCount = shipLengths[len];
        if (shipCount == 0)
          continue;

        for (int r = 0; r < N; r++) {
          for (int c = 0; c <= N - len; c++) {
            boolean coversAny = false;
            for (Point hp : activeHits) {
              if (hp.r == r && hp.c >= c && hp.c < c + len) {
                coversAny = true;
                break;
              }
            }
            if (!coversAny)
              continue;

            boolean ok = true;
            for (int k = 0; k < len; k++) {
              char state = userGrid[r][c + k];
              if (state == Miss || state == Killed) {
                ok = false;
                break;
              }
            }
            if (ok) {
              for (int k = 0; k < len; k++) {
                if (userGrid[r][c + k] == Unseen) {
                  weights[r][c + k] += shipCount;
                }
              }
            }
          }
        }

        if (len > 1) {
          for (int r = 0; r <= N - len; r++) {
            for (int c = 0; c < N; c++) {
              boolean coversAny = false;
              for (Point hp : activeHits) {
                if (hp.c == c && hp.r >= r && hp.r < r + len) {
                  coversAny = true;
                  break;
                }
              }
              if (!coversAny)
                continue;

              boolean ok = true;
              for (int k = 0; k < len; k++) {
                char state = userGrid[r + k][c];
                if (state == Miss || state == Killed) {
                  ok = false;
                  break;
                }
              }
              if (ok) {
                for (int k = 0; k < len; k++) {
                  if (userGrid[r + k][c] == Unseen) {
                    weights[r + k][c] += shipCount;
                  }
                }
              }
            }
          }
        }
      }
    }

    return weights;
  }

  static boolean isAllZero(int[][] w) {
    for (int r = 0; r < N; r++) {
      for (int c = 0; c < N; c++) {
        if (w[r][c] > 0)
          return false;
      }
    }
    return true;
  }

  static int getTargetOrientation(List<Point> activeHits) {
    if (activeHits.size() < 2)
      return -1;
    Point first = activeHits.get(0);
    boolean sameRow = true;
    boolean sameCol = true;
    for (int i = 1; i < activeHits.size(); i++) {
      Point p = activeHits.get(i);
      if (p.r != first.r)
        sameRow = false;
      if (p.c != first.c)
        sameCol = false;
    }
    if (sameRow)
      return 0;
    if (sameCol)
      return 1;
    return -1;
  }

  static double[][] getCellMultipliers() {
    double[][] mult = new double[N][N];

    int totalRemainingShips = 0;
    for (int len = 1; len <= L; len++) {
      totalRemainingShips += len * shipLengths[len];
    }
    int knownShipCellsTotal = 0;
    for (int r = 0; r < N; r++) {
      for (int c = 0; c < N; c++) {
        if (userGrid[r][c] == Hit || userGrid[r][c] == Killed) {
          knownShipCellsTotal++;
        }
      }
    }
    int remainingShipsToFind = totalRemainingShips - knownShipCellsTotal;

    int scannedRemainingShips = 0;
    int unscannedUnseenCells = 0;
    boolean[][] inScannedBlock = new boolean[N][N];

    if (blocks.isEmpty()) {
      for (int r = 0; r < N; r++) {
        for (int c = 0; c < N; c++) {
          if (userGrid[r][c] == Unseen) {
            unscannedUnseenCells++;
          }
        }
      }
    } else {
      for (Block b : blocks) {
        if (b.scanned) {
          int totalCount = 0;
          for (Scan scan : scansList) {
            if (scan.r1 == b.r1 && scan.c1 == b.c1 && scan.r2 == b.r2 && scan.c2 == b.c2) {
              totalCount = scan.totalCount;
              break;
            }
          }

          int knownShips = 0;
          int unseen = 0;
          for (int r = b.r1; r <= b.r2; r++) {
            for (int c = b.c1; c <= b.c2; c++) {
              inScannedBlock[r][c] = true;
              if (userGrid[r][c] == Hit || userGrid[r][c] == Killed) {
                knownShips++;
              } else if (userGrid[r][c] == Unseen) {
                unseen++;
              }
            }
          }
          int rem = Math.max(0, totalCount - knownShips);
          scannedRemainingShips += rem;

          double density = 0.0;
          if (unseen > 0) {
            density = (double) rem / unseen;
          }

          for (int r = b.r1; r <= b.r2; r++) {
            for (int c = b.c1; c <= b.c2; c++) {
              mult[r][c] = density;
            }
          }
        } else {
          for (int r = b.r1; r <= b.r2; r++) {
            for (int c = b.c1; c <= b.c2; c++) {
              if (userGrid[r][c] == Unseen) {
                unscannedUnseenCells++;
              }
            }
          }
        }
      }
    }

    int unscannedRemainingShips = Math.max(0, remainingShipsToFind - scannedRemainingShips);
    double unscannedDensity = 0.0;
    if (unscannedUnseenCells > 0) {
      unscannedDensity = (double) unscannedRemainingShips / unscannedUnseenCells;
    }

    for (int r = 0; r < N; r++) {
      for (int c = 0; c < N; c++) {
        if (!inScannedBlock[r][c]) {
          mult[r][c] = unscannedDensity;
        }
      }
    }

    return mult;
  }

  static Point getGuaranteedShot() {
    for (int r = 0; r < N; r++) {
      for (int c = 0; c < N; c++) {
        if (userGrid[r][c] == Unseen && knownShipsGrid[r][c]) {
          return new Point(r, c);
        }
      }
    }
    return null;
  }

  static Point getNextShot(List<Point> activeHits) {
    Point guaranteed = getGuaranteedShot();
    if (guaranteed != null)
      return guaranteed;

    if (!activeHits.isEmpty()) {
      int[][] targetWeights = getTargetWeights(activeHits);

      Point bestNeighbor = null;
      int maxWeight = -1;

      for (Point hp : activeHits) {
        int[] dr = { -1, 1, 0, 0 };
        int[] dc = { 0, 0, -1, 1 };
        for (int i = 0; i < 4; i++) {
          int nr = hp.r + dr[i];
          int nc = hp.c + dc[i];
          if (nr >= 0 && nr < N && nc >= 0 && nc < N && userGrid[nr][nc] == Unseen) {
            int w = targetWeights[nr][nc];
            if (w > maxWeight) {
              maxWeight = w;
              bestNeighbor = new Point(nr, nc);
            }
          }
        }
      }

      if (bestNeighbor != null)
        return bestNeighbor;

      for (int r = 0; r < N; r++) {
        for (int c = 0; c < N; c++) {
          if (userGrid[r][c] == Unseen) {
            int w = targetWeights[r][c];
            if (w > maxWeight) {
              maxWeight = w;
              bestNeighbor = new Point(r, c);
            }
          }
        }
      }
      if (bestNeighbor != null)
        return bestNeighbor;
    }

    int[][] baseWeights = getBaseWeights();
    double[][] mult = getCellMultipliers();

    Point bestCell = null;
    double maxCombined = -1;

    for (int r = 0; r < N; r++) {
      for (int c = 0; c < N; c++) {
        if (userGrid[r][c] == Unseen) {
          double comb = baseWeights[r][c] * mult[r][c];
          double tieBreaker = 1e-4 * ((N / 2.0 - Math.abs(r - N / 2.0)) + (N / 2.0 - Math.abs(c - N / 2.0)));
          comb += tieBreaker;
          if (comb > maxCombined) {
            maxCombined = comb;
            bestCell = new Point(r, c);
          }
        }
      }
    }

    return bestCell;
  }
}