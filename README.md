# Battleships AI Player

An advanced Battleships player built in Java. It uses a **Ship Placement Probability Map (PPM)** algorithm to evaluate search heuristics, leverages tomographic deductions from scans, and uses self-correcting target probes to resolve touching ships.

---

## Step-by-Step Instructions

### 1. Compilation
To compile the Java source files, run:
```bash
javac Battleships.java BattleshipsTester.java
```

---

### 2. Testing the Player
You can run the player using the provided local tester (`BattleshipsTester`).

#### Option A: Run Without Visualizer (Recommended for fast CLI feedback)
To run a specific seed (e.g., Seed 1) in headless mode:
```bash
java BattleshipsTester -exec "java Battleships" -seed 1 -debug -novis
```
For a larger grid (e.g., Seed 2):
```bash
java BattleshipsTester -exec "java Battleships" -seed 2 -debug -novis
```

#### Option B: Run With Visualizer
To run a specific seed with the visual graphics interface:
```bash
java BattleshipsTester -exec "java Battleships" -seed 1 -debug
```

---

### 3. Checking the Decision Logs
Every time the player runs, it outputs detailed algorithmic logs (including probability heatmaps, active hit counts, block scan details, and targeting orientations) to:
* **`game.log`**

You can inspect this file to trace the player's choices step-by-step:
```bash
tail -n 50 game.log
```

---

### 4. Cleaning Up Build Artifacts
To delete the compiled class files and reset the directory:
```bash
rm -f *.class
```
*(Or recursively: `find . -name "*.class" -delete`)*
