-- A5M2 で postgres データベースに接続した状態で実行してください
-- （データベース「kintai」を新規作成します）

CREATE DATABASE kintai
  WITH
  OWNER = postgres
  ENCODING = 'UTF8'
  TEMPLATE = template0;

-- 作成後、A5M2 の接続先を次のように設定:
--   ホスト: localhost
--   ポート: 5432
--   データベース: kintai
--   ユーザー: postgres
--   パスワード: （ご自身の PostgreSQL パスワード）
--
-- テーブルはアプリ起動時に Hibernate が自動作成します（ddl-auto=update）
