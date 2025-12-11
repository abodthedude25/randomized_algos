package main;

import coins.StrongSharedCoin;
import java.util.concurrent.atomic.AtomicInteger;

public class CoinArena {
    public static void main(String[] args) throws InterruptedException {
        int N = 5; 
        System.out.println("=========================================");
        System.out.println("      STRONG COIN VISUALIZER (Arena)     ");
        System.out.println("=========================================");
        System.out.println("Visualizing the Random Walk sum.");
        System.out.println("Goal: Drift past +/- Threshold to force agreement.\n");

        // Custom simulation variables
        AtomicInteger debugSum = new AtomicInteger(0);
        int threshold = 100; // Visual threshold

        // Create threads that just vote randomly (simulating the StrongCoin logic)
        Thread[] threads = new Thread[N];
        for (int i = 0; i < N; i++) {
            threads[i] = new Thread(() -> {
                // Run until we drift far enough
                while (Math.abs(debugSum.get()) < threshold) {
                    int vote = Math.random() > 0.5 ? 1 : -1;
                    debugSum.addAndGet(vote);
                    try { Thread.sleep(30); } catch (Exception e) {}
                }
            });
        }

        for (Thread t : threads) t.start();

        // Visualization Loop
        while (anyThreadAlive(threads)) {
            int s = debugSum.get();
            printBar(s, threshold);
            Thread.sleep(50);
        }
        
        System.out.println("\n\nFinal Sum: " + debugSum.get());
        if (debugSum.get() >= threshold) System.out.println("RESULT: All processes decide 1");
        else System.out.println("RESULT: All processes decide 0");
    }

    private static boolean anyThreadAlive(Thread[] threads) {
        for (Thread t : threads) if (t.isAlive()) return true;
        return false;
    }

    private static void printBar(int sum, int threshold) {
        StringBuilder sb = new StringBuilder();
        int width = 60;
        int center = width / 2;
        
        // Scale sum to fit in the bar
        double scale = (double) (width / 2) / threshold;
        int pos = center + (int)(sum * scale);
        
        // Clamp
        if (pos < 0) pos = 0;
        if (pos >= width) pos = width - 1;

        sb.append("[");
        for (int i = 0; i < width; i++) {
            if (i == pos) sb.append("O"); // The coin state
            else if (i == center) sb.append("|"); // Zero line
            else if (Math.min(center, pos) < i && i < Math.max(center, pos)) sb.append("-");
            else sb.append(" ");
        }
        sb.append("]");
        System.out.print("\r" + sb.toString() + " Sum: " + sum);
    }
}