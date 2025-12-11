package main;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * ASCII Visualizer for Strong Shared Coin Random Walk
 * 
 * Watch the "tug-of-war" between processes in real-time!
 * The sum drifts randomly until it crosses the threshold,
 * at which point all processes agree on the result.
 */
public class CoinArena {
    
    public static void main(String[] args) throws InterruptedException {
        int N = 5;
        int threshold = 100;
        
        System.out.println("╔═══════════════════════════════════════════════════════════════╗");
        System.out.println("║           STRONG SHARED COIN VISUALIZER (Arena)               ║");
        System.out.println("╠═══════════════════════════════════════════════════════════════╣");
        System.out.println("║  Watch " + N + " processes participate in a random walk.            ║");
        System.out.println("║  Goal: Drift past ±" + threshold + " threshold to force agreement.       ║");
        System.out.println("║                                                               ║");
        System.out.println("║  [O] = Current sum position                                   ║");
        System.out.println("║  [|] = Zero (center)                                          ║");
        System.out.println("║  Left = Negative (decide 0)   Right = Positive (decide 1)    ║");
        System.out.println("╚═══════════════════════════════════════════════════════════════╝");
        System.out.println();
        
        // Shared state
        AtomicInteger sum = new AtomicInteger(0);
        AtomicBoolean running = new AtomicBoolean(true);
        
        // Create voting threads
        Thread[] voters = new Thread[N];
        for (int i = 0; i < N; i++) {
            final int pid = i;
            voters[i] = new Thread(() -> {
                while (running.get() && Math.abs(sum.get()) < threshold) {
                    // Random vote: +1 or -1
                    int vote = Math.random() > 0.5 ? 1 : -1;
                    sum.addAndGet(vote);
                    
                    // Small delay for visualization
                    try { Thread.sleep(20 + (int)(Math.random() * 20)); } 
                    catch (Exception e) { break; }
                }
            }, "Voter-" + pid);
        }
        
        // Start all voters
        for (Thread t : voters) t.start();
        
        // Visualization loop
        int frameCount = 0;
        while (anyAlive(voters)) {
            int s = sum.get();
            printFrame(s, threshold, frameCount++);
            Thread.sleep(50);
        }
        
        running.set(false);
        for (Thread t : voters) t.join();
        
        // Final result
        int finalSum = sum.get();
        System.out.println("\n");
        System.out.println("╔═══════════════════════════════════════════════════════════════╗");
        System.out.printf("║  FINAL SUM: %+4d                                              ║%n", finalSum);
        System.out.println("╠═══════════════════════════════════════════════════════════════╣");
        if (finalSum >= threshold) {
            System.out.println("║  ✓ AGREEMENT: All processes decide 1 (positive drift)        ║");
        } else if (finalSum <= -threshold) {
            System.out.println("║  ✓ AGREEMENT: All processes decide 0 (negative drift)        ║");
        } else {
            System.out.println("║  ? Threshold not reached (simulation ended early)            ║");
        }
        System.out.println("╚═══════════════════════════════════════════════════════════════╝");
    }
    
    private static boolean anyAlive(Thread[] threads) {
        for (Thread t : threads) {
            if (t.isAlive()) return true;
        }
        return false;
    }
    
    private static void printFrame(int sum, int threshold, int frame) {
        StringBuilder sb = new StringBuilder();
        int width = 60;
        int center = width / 2;
        
        // Scale sum to fit the display
        double scale = (double)(width / 2 - 2) / threshold;
        int pos = center + (int)(sum * scale);
        
        // Clamp to valid range
        pos = Math.max(1, Math.min(width - 2, pos));
        
        // Build the visualization bar
        sb.append("  ");
        sb.append(sum < 0 ? "◀" : " ");
        sb.append("[");
        
        for (int i = 0; i < width; i++) {
            if (i == pos) {
                sb.append("●"); // Current position
            } else if (i == center) {
                sb.append("│"); // Zero line
            } else if (i == 2 || i == width - 3) {
                sb.append("┊"); // Threshold markers
            } else if (Math.min(center, pos) < i && i < Math.max(center, pos)) {
                sb.append("─"); // Trail
            } else {
                sb.append(" ");
            }
        }
        
        sb.append("]");
        sb.append(sum > 0 ? "▶" : " ");
        
        // Add numeric display
        sb.append(String.format(" Sum: %+4d", sum));
        
        // Add activity indicator
        String[] spinner = {"⠋", "⠙", "⠹", "⠸", "⠼", "⠴", "⠦", "⠧", "⠇", "⠏"};
        sb.append(" ").append(spinner[frame % spinner.length]);
        
        System.out.print("\r" + sb.toString());
    }
}
