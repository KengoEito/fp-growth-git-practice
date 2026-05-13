package ex2c;

import java.util.*;

public class MainEx2c {
    public static void main(String[] args) {

        // ex2a / ex2b と同じトランザクション
        List<Set<String>> transactions = new ArrayList<>();

        transactions.add(new HashSet<>(Arrays.asList("ミルク", "パン", "バター"))); // T1
        transactions.add(new HashSet<>(Arrays.asList("ミルク", "パン", "卵"))); // T2
        transactions.add(new HashSet<>(Arrays.asList("ミルク", "パン", "バター", "卵"))); // T3
        transactions.add(new HashSet<>(Arrays.asList("パン", "バター"))); // T4
        transactions.add(new HashSet<>(Arrays.asList("ミルク", "バター"))); // T5
        transactions.add(new HashSet<>(Arrays.asList("パン", "卵"))); // T6
        transactions.add(new HashSet<>(Arrays.asList("ミルク", "卵"))); // T7
        transactions.add(new HashSet<>(Arrays.asList("パン", "バター", "卵"))); // T8

        int[] minsups = { 3, 2 };

        System.out.println("FP-Growth Markdown 出力プログラムを開始します。");
        System.out.println("トランザクション数: " + transactions.size());
        System.out.println();

        for (int minsup : minsups) {
            String dir = "ex2c_minsup" + minsup; // 出力ディレクトリ名

            System.out.println("========================================");
            System.out.println("minsup = " + minsup);
            System.out.println("出力先ディレクトリ: " + dir);
            System.out.println("FP木と条件付きFP木をMarkdown出力します。");
            System.out.println("========================================");

            FPTreeMarkdown.outputAllTreesAsMarkdown(transactions, minsup, dir);

            System.out.println();
        }

        System.out.println("========================================");
        System.out.println("すべてのMarkdown出力が完了しました。");
        System.out.println("========================================");
    }
}
