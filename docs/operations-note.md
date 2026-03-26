# 運用設計メモ

## 1. 実行統制

- 同一ジョブ名 + 業務日 + 対象ファイルで `job_execution_lock` を取得
- ロック取得前にジョブ本体へ進ませない
- 強制終了時は `lock_expires_at` を確認して運用判断する

## 2. 再実行統制

- 失敗ジョブは Spring Batch の restart を優先
- 取込済ファイルは `batch_file_history.file_hash` と `file_name` で誤再取込防止
- Upsert はステージング状態で未反映データだけを再対象化

## 3. 障害一次切り分け

- `batch_job_history.execution_status`
- `batch_step_history.exit_code`
- `record_error_history.error_type`
- `batch_file_history.status`
- `job_execution_lock.lock_status`

## 4. 部分失敗方針

- レコード検証エラーは skip 対象
- skip 件数が閾値超過ならジョブ異常終了
- システム障害は即時停止
- Upsert の楽観ロック競合は retry 対象

## 5. 監査観点

- 起動主体は `actorId` で保存
- 手動起動時は運用IDを設定
- スケジューラ起動時は `system` を利用
- ファイルハッシュ、件数、出力ファイル名まで追跡可能

## 6. 本番運用時の注意

- `prod` では DB 初期化を自動実行しない
- 入力ディレクトリ権限は最小権限で付与
- ログ保管と DB 監査テーブル保管の保持期間を別管理
- 監査テーブル削除は原則禁止

## 7. 変更管理メモ

- chunk size, skip limit, retry limit, cron は設定ファイルで変更
- 変更時は性能試験、再実行試験、監査確認を同時に実施
- 新しい CSV 項目追加時は DTO、バリデーション、DDL、レポート影響を必ず同時確認
