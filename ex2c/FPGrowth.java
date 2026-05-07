package ex2c;

import java.util.*;
import java.io.*;   // ★ これを追加

public class FPGrowth {

    // ==============================
    // DBアクセス回数のカウンタ
    // ==============================
    private static int dbAccessCount = 0;

    public static void resetDbAccessCount() {
        dbAccessCount = 0;
    }

    public static int getDbAccessCount() {
        return dbAccessCount;
    }

    // ==============================
    // ノードクラス（FP木の1ノード）
    // ==============================
    public static class FPNode {
        String item;                       // このノードが表すアイテム（rootはnull）
        int count;                         // 出現回数
        FPNode parent;                     // 親ノード
        Map<String, FPNode> children;      // 子ノード
        FPNode next;                       // ヘッダテーブル用 node-link

        FPNode(String item, FPNode parent) {
            this.item = item;
            this.parent = parent;
            this.count = 0;                // ノードが、トランザクションの共通パスとして何回通過されたか
            this.children = new HashMap<>();
            this.next = null;
        }
    }

    // ==============================
    // ヘッダテーブルの1行(アイテムごとの索引表)
    // ==============================
    public static class HeaderTableEntry {
        String item;
        int frequency;   // この木の中でのそのアイテムの頻度
        FPNode head;     // node-link の先頭ノード

        HeaderTableEntry(String item, int frequency) {
            this.item = item;
            this.frequency = frequency; // FP-treeの中での総出現回数
            this.head = null;           // アイテムを持つ最初のノード
        }
    }

    // ==============================
    // 条件付きパターンベースの1本分
    // ==============================
    public static class CondPattern {
        List<String> items;  // prefix のアイテム列
        int count;           // そのパスの重み（出現回数）

        CondPattern(List<String> items, int count) {
            this.items = items;
            this.count = count;
        }
    }

    // ==============================
    // 条件付きFP木を返す用のラッパ
    // ==============================
    public static class ConditionalTree {
        FPNode root;
        List<HeaderTableEntry> headerList;

        ConditionalTree(FPNode root, List<HeaderTableEntry> headerList) {
            this.root = root;
            this.headerList = headerList;
        }
    }

    // ==============================
    // メインAPI：FP-growth本体
    // ==============================
    public static List<Map<Set<String>, Integer>> fpgrowth(
            List<Set<String>> transactions, int minsup) {

        List<Map<Set<String>, Integer>> resultBySize = new ArrayList<>(); // L1, L2, L3… をまとめるリスト

        if (transactions == null || transactions.isEmpty()) { // トランザクションが空なら、結果も空で返して終了
            return resultBySize;
        }

        // --------------------------
        // 1回目スキャン：アイテム頻度を数える
        // --------------------------
        Map<String, Integer> itemCount = new HashMap<>();
        for (Set<String> transaction : transactions) {
            dbAccessCount++;  // 1トランザクション読み込み = 1アクセス
            for (String item : transaction) {
                itemCount.merge(item, 1, Integer::sum); // アイテムを数える
            }
        }

        // minsup を満たすアイテムだけ残す（support > minsup）
        Map<String, Integer> frequentCounts = new HashMap<>(); // minsupチェックが完了している頻出アイテムの集合
        for (Map.Entry<String, Integer> e : itemCount.entrySet()) {
            if (e.getValue() > minsup) { // // support > minsup
                frequentCounts.put(e.getKey(), e.getValue());
            }
        }
        if (frequentCounts.isEmpty()) { // ここで全く頻出アイテムがない場合は即終了
            return resultBySize;
        }

        // --------------------------
        // ヘッダテーブル作成
        // --------------------------
        List<HeaderTableEntry> headerList = new ArrayList<>();
        Map<String, HeaderTableEntry> headerTable = new HashMap<>();
        for (Map.Entry<String, Integer> e : frequentCounts.entrySet()) {
            HeaderTableEntry entry = new HeaderTableEntry(e.getKey(), e.getValue());
            headerList.add(entry);
            headerTable.put(e.getKey(), entry);
        }

        // マイニング用：ヘッダを頻度の小さい順に並べ替える
        headerList.sort(Comparator.comparingInt(h -> h.frequency));

        // 挿入用の順序（頻度の大きい順）
        List<String> insertOrder = new ArrayList<>(frequentCounts.keySet());
        insertOrder.sort((a, b) -> Integer.compare(frequentCounts.get(b), frequentCounts.get(a)));

        Map<String, Integer> orderIndex = new HashMap<>(); // アイテムごとの「順番のインデックス」
        for (int i = 0; i < insertOrder.size(); i++) {
            orderIndex.put(insertOrder.get(i), i);
        }

        // --------------------------
        // 2回目スキャン：FP-tree 構築
        // --------------------------
        FPNode root = new FPNode(null, null);

        for (Set<String> transaction : transactions) {
            dbAccessCount++;  // 2回目の読み込みもカウント

            // 頻出アイテムだけ取り出し、決まった順序で並べる
            List<String> filtered = new ArrayList<>(); // 各prefixを頻出アイテムだけ残した状態（パスごとに内容が変わる）
            for (String item : transaction) {
                if (frequentCounts.containsKey(item)) {
                    filtered.add(item);
                }
            }
            if (filtered.isEmpty()) {
                continue;
            }

            filtered.sort(Comparator.comparingInt(orderIndex::get));

            insertTransaction(root, filtered, headerTable);
        }

        // --------------------------
        // FP-tree を再帰的にマイニング
        // --------------------------
        mineFPTree(root, headerList, new LinkedHashSet<>(), minsup, resultBySize);

        return resultBySize;
    }

    // ==============================
    // FP-treeだけ構築して返す（マイニングはしない）
    // ==============================
    public static class TreeInfo {
        public FPNode root;
        public List<HeaderTableEntry> headerList;

        public TreeInfo(FPNode root, List<HeaderTableEntry> headerList) {
            this.root = root;
            this.headerList = headerList;
        }
    }

    public static TreeInfo buildFPTreeOnly(List<Set<String>> transactions, int minsup) {

        if (transactions == null || transactions.isEmpty()) {
            return null;
        }

        // 1回目スキャン：アイテム頻度を数える
        Map<String, Integer> itemCount = new HashMap<>();
        for (Set<String> transaction : transactions) {
            dbAccessCount++;  // 1トランザクション読み込み = 1アクセス
            for (String item : transaction) {
                itemCount.merge(item, 1, Integer::sum);
            }
        }

        // minsup を満たすアイテムだけ残す（support > minsup）
        Map<String, Integer> frequentCounts = new HashMap<>();
        for (Map.Entry<String, Integer> e : itemCount.entrySet()) {
            if (e.getValue() > minsup) {
                frequentCounts.put(e.getKey(), e.getValue());
            }
        }
        if (frequentCounts.isEmpty()) {
            return null;
        }

        // ヘッダテーブル作成
        List<HeaderTableEntry> headerList = new ArrayList<>();
        Map<String, HeaderTableEntry> headerTable = new HashMap<>();
        for (Map.Entry<String, Integer> e : frequentCounts.entrySet()) {
            HeaderTableEntry entry = new HeaderTableEntry(e.getKey(), e.getValue());
            headerList.add(entry);
            headerTable.put(e.getKey(), entry);
        }
        // マイニング用：頻度の小さい順
        headerList.sort(Comparator.comparingInt(h -> h.frequency));

        // 挿入用の順序（頻度の大きい順）
        List<String> insertOrder = new ArrayList<>(frequentCounts.keySet());
        insertOrder.sort((a, b) -> Integer.compare(frequentCounts.get(b), frequentCounts.get(a)));
        Map<String, Integer> orderIndex = new HashMap<>();
        for (int i = 0; i < insertOrder.size(); i++) {
            orderIndex.put(insertOrder.get(i), i);
        }

        // FP-tree構築
        FPNode root = new FPNode(null, null);

        for (Set<String> transaction : transactions) {
            dbAccessCount++;  // 2回目の読み込みもカウント

            List<String> filtered = new ArrayList<>();
            for (String item : transaction) {
                if (frequentCounts.containsKey(item)) {
                    filtered.add(item);
                }
            }
            if (filtered.isEmpty()) {
                continue;
            }
            filtered.sort(Comparator.comparingInt(orderIndex::get));
            insertTransaction(root, filtered, headerTable);
        }

        return new TreeInfo(root, headerList);
    }

    // ==============================
    // トランザクション1つをFP-treeに挿入
    // ==============================
    private static void insertTransaction(FPNode node,
                                          List<String> items,
                                          Map<String, HeaderTableEntry> headerTable) {
        if (items.isEmpty()) { // 空なら空で返す
            return;
        }

        String first = items.get(0);  // 先頭のアイテム
        FPNode child = node.children.get(first); // node.children にそのアイテムの子があるか探す

        if (child == null) { // 子がなければ新しい FPNode を作って子として登録
            child = new FPNode(first, node);
            node.children.put(first, child);

            // ヘッダテーブルの node-link に接続
            HeaderTableEntry entry = headerTable.get(first);
            if (entry.head == null) {
                entry.head = child;
            } else {
                FPNode p = entry.head;
                while (p.next != null) {
                    p = p.next;
                }
                p.next = child;
            }
        }

        // カウント＋1
        child.count++;

        if (items.size() > 1) {
            insertTransaction(child, items.subList(1, items.size()), headerTable);
        }
    }

    // ==============================
    // FP-tree のマイニング本体
    // ==============================
    private static void mineFPTree(FPNode root,
                                   List<HeaderTableEntry> headerList,
                                   Set<String> suffix,
                                   int minsup,
                                   List<Map<Set<String>, Integer>> resultBySize) {

        // ヘッダリストは頻度の小さい順に並んでいる想定
        for (HeaderTableEntry header : headerList) {
            String item = header.item;
            int support = header.frequency;

            // 新しいアイテム集合 = suffix ∪ {item}
            Set<String> newSuffix = new LinkedHashSet<>(suffix); // 再帰の中で {アイテム1}, {アイテム1, アイテム2}, … 
            newSuffix.add(item);

            // 結果に追加（L1, L2, ... に振り分け）
            addToResult(resultBySize, newSuffix, support);

            // 条件付きパターンベースを作成
            List<CondPattern> patternBase = getConditionalPatternBase(header);
            if (patternBase.isEmpty()) {
                continue;
            }

            // 条件付きFP-tree を構築
            ConditionalTree condTree = buildConditionalFPTree(patternBase, minsup);
            if (condTree == null || condTree.headerList.isEmpty()) {
                continue;
            }

            // 再帰的にマイニング
            mineFPTree(condTree.root, condTree.headerList, newSuffix, minsup, resultBySize);
        }
    }

    // ==============================
    // 条件付きパターンベースの構築
    // ==============================
    public static List<CondPattern> getConditionalPatternBase(HeaderTableEntry entry) {
        List<CondPattern> base = new ArrayList<>();

        FPNode node = entry.head;
        while (node != null) {
            int count = node.count;
            List<String> path = new ArrayList<>(); // itemを入れる箱

            FPNode parent = node.parent;
            while (parent != null && parent.item != null) {
                path.add(parent.item);
                parent = parent.parent;
            }

            if (!path.isEmpty()) {
                // root側から順になるよう反転
                Collections.reverse(path);
                base.add(new CondPattern(path, count)); // path が空でなければ CondPattern(path, count) として登録
            }

            node = node.next;
        }

        return base;
    }

    // ==============================
    // 条件付きFP-treeの構築
    // ==============================
    public static ConditionalTree buildConditionalFPTree(List<CondPattern> patternBase,
                                                          int minsup) {

        // 1. パターンベースからアイテム頻度を数える
        Map<String, Integer> itemCount = new HashMap<>();
        for (CondPattern pat : patternBase) {
            for (String item : pat.items) {
                itemCount.merge(item, pat.count, Integer::sum);
            }
        }

        // minsup を満たすアイテムだけ残す
        Map<String, Integer> frequentCounts = new HashMap<>();
        for (Map.Entry<String, Integer> e : itemCount.entrySet()) {
            if (e.getValue() > minsup) {
                frequentCounts.put(e.getKey(), e.getValue());
            }
        }
        if (frequentCounts.isEmpty()) { // アイテムが空ならnullを返す
            return null;
        }

        // ヘッダテーブル（条件付き木用）
        List<HeaderTableEntry> headerList = new ArrayList<>(); // mineFPTree の中で「どの順番で掘るか」 に使う
        Map<String, HeaderTableEntry> headerTable = new HashMap<>();
        for (Map.Entry<String, Integer> e : frequentCounts.entrySet()) {
            HeaderTableEntry entry = new HeaderTableEntry(e.getKey(), e.getValue());
            headerList.add(entry);
            headerTable.put(e.getKey(), entry);
        }
        // マイニング用：頻度の小さい順
        headerList.sort(Comparator.comparingInt(h -> h.frequency));

        // 挿入用：頻度の大きい順
        List<String> insertOrder = new ArrayList<>(frequentCounts.keySet()); // 頻度降順に並んだアイテムリスト
        insertOrder.sort((a, b) -> Integer.compare(frequentCounts.get(b), frequentCounts.get(a)));
        Map<String, Integer> orderIndex = new HashMap<>(); // アイテム → その順番のインデックス
        for (int i = 0; i < insertOrder.size(); i++) {
            orderIndex.put(insertOrder.get(i), i);
        }

        FPNode root = new FPNode(null, null);

        // 2. 条件付きパターンベースから木を構築
        for (CondPattern pat : patternBase) {
            List<String> filtered = new ArrayList<>();
            for (String item : pat.items) {
                if (frequentCounts.containsKey(item)) {
                    filtered.add(item);
                }
            }
            if (filtered.isEmpty()) { // 
                continue;
            }

            filtered.sort(Comparator.comparingInt(orderIndex::get));
            insertConditional(root, filtered, headerTable, pat.count);
        }

        return new ConditionalTree(root, headerList); // 「条件付き木の root とヘッダリスト」をセットで返す
    }

    // ==============================
    // 条件付き木への挿入
    // ==============================
    private static void insertConditional(FPNode node,
                                          List<String> items, // prefix のアイテム列（頻度降順で整形済み）
                                          Map<String, HeaderTableEntry> headerTable,
                                          int count) {
        if (items.isEmpty()) { // 挿入すべきアイテムがもう無ければ終了
            return;
        }

        String first = items.get(0);
        FPNode child = node.children.get(first);

        if (child == null) { // FPNode→親の children に登録→ヘッダテーブルのentry.headからnextで続いているやつの末尾にこのノードをつなぐ
            child = new FPNode(first, node);
            node.children.put(first, child);

            HeaderTableEntry entry = headerTable.get(first);
            if (entry.head == null) {
                entry.head = child;
            } else {
                FPNode p = entry.head;
                while (p.next != null) {
                    p = p.next;
                }
                p.next = child;
            }
        }

        child.count += count; // countの分だけ加算

        if (items.size() > 1) {
            insertConditional(child, items.subList(1, items.size()), headerTable, count);
        }
    }

    // ==============================
    // 結果リスト（L1, L2, ...）への追加
    // ==============================
    private static void addToResult(List<Map<Set<String>, Integer>> resultBySize,
                                    Set<String> itemset,
                                    int support) {
        int size = itemset.size();
        while (resultBySize.size() < size) {
            resultBySize.add(new HashMap<>());
        }
        Map<Set<String>, Integer> Lk = resultBySize.get(size - 1);
        // 同じ集合が二重で入ることはFP-growthの性質上ほぼないが、
        // 念のため上書きにしておく
        Lk.put(itemset, support);
    }
}
