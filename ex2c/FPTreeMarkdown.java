package ex2c;

import java.io.*;
import java.util.*;

import ex2c.FPGrowth.*;
    // FPNode, HeaderTableEntry, CondPattern, ConditionalTree, TreeInfo を使う

public class FPTreeMarkdown {

    // 文字列結合ユーティリティ
    private static String joinItems(Collection<String> items, String sep) {
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (String s : items) {
            if (!first) sb.append(sep);
            sb.append(s);
            first = false;
        }
        return sb.toString();
    }

    // 木をMarkdown形式でファイルに出力
    private static void writeTreeMarkdown(String filepath,
                                          String title,
                                          FPNode root,
                                          List<HeaderTableEntry> headerList) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(filepath))) {

            pw.println("# " + title);
            pw.println();

            // 木構造
            printNodeMarkdown(root, pw, 0);

            // ヘッダテーブルも併記
            pw.println();
            pw.println("## Header Table");
            for (HeaderTableEntry h : headerList) {
                pw.println("- " + h.item + " (freq=" + h.frequency + ")");
            }

            pw.flush();
            System.out.println("[OK] Markdown 出力: " + filepath);

        } catch (IOException e) {
            System.err.println("[ERROR] Markdown 出力に失敗: " + filepath);
            e.printStackTrace();
        }
    }

    // ノードをMarkdownの箇条書きで出力
    private static void printNodeMarkdown(FPNode node, PrintWriter pw, int depth) {
        String indent = "  ".repeat(depth);

        if (node.item == null) {
            pw.println(indent + "- root");
        } else {
            pw.println(indent + "- " + node.item + " (count=" + node.count + ")");
        }

        // 子ノードをアイテム名順に並べて出力（見やすさのため）
        List<String> keys = new ArrayList<>(node.children.keySet());
        Collections.sort(keys);

        for (String key : keys) {
            FPNode child = node.children.get(key);
            printNodeMarkdown(child, pw, depth + 1);
        }
    }

    // すべてのFP木（元の木 + 各条件付き木）をMarkdown出力
    public static void outputAllTreesAsMarkdown(List<Set<String>> transactions,
                                                int minsup,
                                                String dirPath) {
        // 出力ディレクトリ作成
        File dir = new File(dirPath);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        // 元のFP-treeを構築
        FPGrowth.resetDbAccessCount();
        TreeInfo info = FPGrowth.buildFPTreeOnly(transactions, minsup);
        if (info == null) {
            System.out.println("頻出アイテムが存在しないため、FP木は生成されません。");
            return;
        }

        // 元のFP-treeを出力
        String mainPath = dirPath + File.separator + "fp_tree_minsup" + minsup + ".md";
        writeTreeMarkdown(mainPath,
                "FP-tree (minsup = " + minsup + ")",
                info.root,
                info.headerList);

        // 条件付きFP-treeを再帰的にすべて出力
        exploreConditionalTrees(info.root, info.headerList, minsup,
                new LinkedHashSet<>(), dirPath);
    }

    // 条件付きFP-treeをすべてたどってMarkdown出力
    private static void exploreConditionalTrees(FPNode root,
                                                List<HeaderTableEntry> headerList,
                                                int minsup,
                                                LinkedHashSet<String> suffix,
                                                String dirPath) {

        for (HeaderTableEntry header : headerList) {
            String item = header.item;

            // 新しいサフィックス（どの条件の木かを表す）
            LinkedHashSet<String> newSuffix = new LinkedHashSet<>(suffix);
            newSuffix.add(item);

            // 条件付きパターンベースを作成（FPGrowthのメソッドを利用）
            List<CondPattern> patternBase = FPGrowth.getConditionalPatternBase(header);
            if (patternBase.isEmpty()) {
                continue;
            }

            // 条件付きFP-tree を構築
            ConditionalTree condTree = FPGrowth.buildConditionalFPTree(patternBase, minsup);
            if (condTree == null || condTree.headerList.isEmpty()) {
                continue;
            }

            // ファイル名・タイトル用にサフィックス文字列を作成
            String suffixStr = joinItems(newSuffix, "_");
            String fileName = "cond_tree_" + suffixStr + "_minsup" + minsup + ".md";
            String path = dirPath + File.separator + fileName;

            String title = "Conditional FP-tree for {" + joinItems(newSuffix, ", ") + "} (minsup = " + minsup + ")";

            // この条件付き木を出力
            writeTreeMarkdown(path, title, condTree.root, condTree.headerList);

            // さらに、この条件付き木に対して再帰的に条件付き木を掘る
            exploreConditionalTrees(condTree.root, condTree.headerList, minsup, newSuffix, dirPath);
        }
    }
}
