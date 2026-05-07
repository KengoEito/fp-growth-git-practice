package ex2c;

import java.util.*;

public class MainEx2c {
    public static void main(String[] args) {

        // ex2a / ex2b と同じトランザクション
        List<Set<String>> transactions = new ArrayList<>();

        transactions.add(new HashSet<>(Arrays.asList("ミルク", "パン", "バター")));          // T1
        transactions.add(new HashSet<>(Arrays.asList("ミルク", "パン", "卵")));              // T2
        transactions.add(new HashSet<>(Arrays.asList("ミルク", "パン", "バター", "卵")));    // T3
        transactions.add(new HashSet<>(Arrays.asList("パン", "バター")));                  // T4
        transactions.add(new HashSet<>(Arrays.asList("ミルク", "バター")));                // T5
        transactions.add(new HashSet<>(Arrays.asList("パン", "卵")));                      // T6
        transactions.add(new HashSet<>(Arrays.asList("ミルク", "卵")));                    // T7
        transactions.add(new HashSet<>(Arrays.asList("パン", "バター", "卵")));            // T8

        int[] minsups = {3, 2};

        for (int minsup : minsups) {
            System.out.println("================================");
            System.out.println("minsup = " + minsup + " の FP木をMarkdown出力します");
            System.out.println("================================");

            String dir = "ex2c_minsup" + minsup;  // 出力ディレクトリ名
            FPTreeMarkdown.outputAllTreesAsMarkdown(transactions, minsup, dir);

            System.out.println();
        }

        System.out.println("すべてのFP木および条件付きFP木のMarkdown出力が完了しました。");
    }
}
