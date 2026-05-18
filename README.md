# FP-Growth Git Practice

JavaでFP-Growthを実装し、FP木と条件付きFP木をMarkdown形式で出力する課題用リポジトリです。

## 概要

`ex2c/MainEx2c.java` に定義された固定トランザクションを使い、`minsup = 3` と `minsup = 2` の場合についてFP木を作成します。

実行すると、次の内容がMarkdownファイルとして出力されます。

- 元のFP-tree
- 各アイテムを条件としたConditional FP-tree
- 各木のHeader Table

## ディレクトリ構成

```text
.
├── ex2c/
│   ├── FPGrowth.java
│   ├── FPTreeMarkdown.java
│   └── MainEx2c.java
├── ex2c_minsup2/
│   ├── fp_tree_minsup2.md
│   ├── cond_tree_バター_minsup2.md
│   ├── cond_tree_ミルク_minsup2.md
│   └── cond_tree_卵_minsup2.md
└── ex2c_minsup3/
    ├── fp_tree_minsup3.md
    ├── cond_tree_バター_minsup3.md
    └── cond_tree_卵_minsup3.md
```
*ex2c_minsup2とex2c_minsup3は出力結果のフォルダです。

## 主なファイル

| ファイル | 内容 |
| --- | --- |
| `ex2c/FPGrowth.java` | FP木の構築、条件付きパターンベースの作成、条件付きFP木の構築、FP-Growthによる頻出アイテム集合の抽出を行うクラス |
| `ex2c/FPTreeMarkdown.java` | FP木と条件付きFP木をMarkdown形式で出力するクラス |
| `ex2c/MainEx2c.java` | サンプルトランザクションを用意し、`minsup = 3` と `minsup = 2` でMarkdown出力を実行するエントリポイント |

## 実行方法

リポジトリのルートディレクトリで以下を実行します。

```powershell
javac -encoding UTF-8 ex2c\*.java
java ex2c.MainEx2c
```

実行後、`ex2c_minsup2/` と `ex2c_minsup3/` にMarkdownファイルが出力されます。

## 入力データ

`MainEx2c.java` では、以下の8件のトランザクションを使用しています。

| ID | アイテム |
| --- | --- |
| T1 | ミルク, パン, バター |
| T2 | ミルク, パン, 卵 |
| T3 | ミルク, パン, バター, 卵 |
| T4 | パン, バター |
| T5 | ミルク, バター |
| T6 | パン, 卵 |
| T7 | ミルク, 卵 |
| T8 | パン, バター, 卵 |

## 出力例

`ex2c_minsup3/fp_tree_minsup3.md` のようなMarkdownファイルには、FP木が箇条書きで出力され、その後にHeader Tableが続きます。

```text
# FP-tree (minsup = 3)

- root
  - パン (count=...)

## Header Table
- ...
```

## 注意点

この実装では、頻出アイテムの判定に `support > minsup` を使用しています。

また、`HashSet` と `HashMap` を使用している箇所があるため、同じ頻度のアイテムがある場合の内部的な並び順はJavaの実行環境によって変わる可能性があります。
