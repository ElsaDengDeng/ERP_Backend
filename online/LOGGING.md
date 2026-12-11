# Backendの処理追跡ログ

通常起動でAPI、Service、Workflow、Repositoryの開始・終了・失敗と所要時間を記録します。
Hibernate（JPA）とJdbcTemplateが実行するSQLも通常起動で記録します。
コンソールと、起動ディレクトリからの `logs/erp-backend.log` に出力します。
ログは日付または10MBごとに圧縮し、7日・合計100MBを上限に保持します。
`ERP_LOG_FILE` 環境変数で出力先を変更できます。

## リクエストの追跡

全ログに `requestId` と `stage` を付与します。
HTTPレスポンスの `X-Request-ID` を取得し、ログをそのIDで検索してください。
送信側で `X-Request-ID` を指定することもできます。使用可能文字は英数字・`.`・`_`・`-`、最大64文字です。
未指定または形式が不正ならUUIDを生成します。

```text
INFO [requestId=erp-test-001] [stage=API] event=api.start method=GET path=/api/purchase-orders
INFO [requestId=erp-test-001] [stage=SERVICE] event=process.start operation=PurchaseOrderService.findAll(..)
INFO [requestId=erp-test-001] [stage=DB] event=process.start operation=PurchaseOrderRepository.findList(..)
DEBUG [requestId=erp-test-001] [stage=DB] org.hibernate.SQL : select ... from ERP_Online_TEST.dbo.E_PurchaseOrder ...
INFO [requestId=erp-test-001] [stage=DB] event=process.end operation=PurchaseOrderRepository.findList(..) durationMs=12
INFO [requestId=erp-test-001] [stage=SERVICE] event=process.end operation=PurchaseOrderService.findAll(..) durationMs=15
INFO [requestId=erp-test-001] [stage=API] event=api.end method=GET path=/api/purchase-orders status=200 durationMs=20
```

Workflowでは `workflow.transition.*` に業務ID、遷移コード、遷移元・遷移先を記録し、
`workflow.action.*` にアクションコードとハンドラーを記録します。
`transition.applied` はトランザクション内の変更です。直後のService/Workflowの
`process.error` があればロールバックの可能性があり、確定済みとは扱わないでください。

## 実行SQLを確認する

Backendを再起動すると、特別なプロファイル設定なしでSQLが出力されます。
`org.hibernate.SQL` と `org.springframework.jdbc.core.JdbcTemplate` のDEBUGログを検索してください。
HibernateとJdbcTemplateのSQLに同じrequestIdが付くため、Repository以外からのDB操作や
トランザクション終了時のSQLも追跡できます。stageはSQL発行時の呼び出し元に従うため、
トランザクション終了時などにはSERVICEやWORKFLOWが付くこともあります。
SQLのパラメーターは `?` で表示され、バインド値は出力しません。
`spring.jpa.show-sql=false` のまま、ロガー経由でコンソールとファイルへ出力します。

HTTP本文、クエリ文字列、認証ヘッダー、メソッドの引数・戻り値、SQLのバインド値は記録しません。
予期しないAPI例外は診断用にスタックトレースを記録します。
現在の同期APIが対象です。Spring AOP経由の呼び出しを記録するため、同一クラス内の
メソッド呼び出しや、非同期・別スレッドへのMDC引き継ぎは対象外です。
