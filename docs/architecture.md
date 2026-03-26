# 全体方針

- 業務処理と運用統制を分離する
- ファイル、ジョブ、レコードそれぞれに監査履歴を残す
- リスタートとリランを両立しつつ、誤再取込を防止する
- ロックと JobParameters を併用して多重起動を抑止する
- 機微情報はログではなく DB 監査領域で追跡する

# アーキテクチャ説明

## レイヤ

- `batch.job`
  - Job/Step 定義
- `batch.reader / processor / writer`
  - Spring Batch の chunk 処理
- `service / service.impl`
  - 業務サービスと統制サービス
- `infra.*`
  - CSV, DB, lock, report, file, audit, mail のインフラ実装
- `domain.entity / model / enums`
  - 永続化モデルと入出力モデル

## 主要設計判断

- CSV 取込は OpenCSV ベースの逐次読込
- DB 更新は `JdbcTemplate` による chunk 単位 upsert
- 監査は Spring Batch メタテーブルとは別に業務監査テーブルへ記録
- ロックは `job_execution_lock` を用いた DB 制御
- レポート出力は CSV / Excel を分離し、メール送信はインターフェースだけ先行定義

# 処理フロー

## CSV取込

1. `csvImportPrecheckStep`
2. ディレクトリ確認
3. 入力ファイル存在確認
4. ファイル名・拡張子・0バイト・ヘッダ・件数上限・SHA-256 検証
5. `batch_file_history` 登録
6. 実行ロック取得
7. `csvImportStep`
8. OpenCSV で 1 行ずつ読込
9. Processor で DTO 化と業務検証
10. 正常行のみ `customer_data_staging` 保存
11. スキップ行は `record_error_history` とエラーファイルへ出力
12. ジョブ後処理で archive / error 配下へファイル移動

## DB更新

1. `customerUpsertPrecheckStep`
2. 対象 `fileHistoryId` 確認
3. 実行ロック取得
4. `customerUpsertStep`
5. ステージングをカーソル読込
6. 既存データ比較
7. insert / update / no change を判定
8. 楽観ロック条件付きで更新
9. ステージングの `processing_status` 更新
10. 件数を JobExecutionContext と監査テーブルへ反映

## 日次レポート

1. `dailyReportPrecheckStep`
2. 業務日ロック取得
3. `dailyReportOutputStep`
4. 集計 SQL 実行
5. CSV 出力
6. Excel 出力
7. `report_history` 保存

# ディレクトリ構成

```text
.
├── docs
│   ├── architecture.md
│   └── operations-note.md
├── src
│   ├── main
│   │   ├── java/com/example/batch
│   │   │   ├── api/admin
│   │   │   ├── app
│   │   │   ├── batch/config
│   │   │   ├── batch/job
│   │   │   ├── batch/listener
│   │   │   ├── batch/processor
│   │   │   ├── batch/reader
│   │   │   ├── batch/writer
│   │   │   ├── common/constants
│   │   │   ├── common/exception
│   │   │   ├── common/logging
│   │   │   ├── common/util
│   │   │   ├── domain/entity
│   │   │   ├── domain/enums
│   │   │   ├── domain/model
│   │   │   ├── infra/audit
│   │   │   ├── infra/csv
│   │   │   ├── infra/db
│   │   │   ├── infra/file
│   │   │   ├── infra/lock
│   │   │   ├── infra/mail
│   │   │   ├── infra/report
│   │   │   ├── repository
│   │   │   ├── scheduler
│   │   │   ├── service
│   │   │   └── service/impl
│   │   └── resources
│   │       ├── application*.yml
│   │       ├── logback-spring.xml
│   │       ├── samples
│   │       └── schema.sql
│   └── test
│       ├── java/com/example/batch
│       └── resources
├── pom.xml
└── README.md
```

# 今後の拡張ポイント

- `infra.mail.ReportNotificationGateway` に Jakarta Mail 実装を追加
- `infra.report` に PDF 出力実装を追加
- `batch.partition` 配下に大規模ファイル向けパーティション実装を追加
- `infra.file` に SFTP / PGP 処理を追加
