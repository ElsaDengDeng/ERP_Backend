SET NOCOUNT ON;
SET XACT_ABORT ON;

DECLARE @Json nvarchar(max) = N'[
  {
    "businessType": "SAMPLE_REQUEST",
    "workflowCode": "SAMPLE_REQUEST_PROCESSING",
    "name": "見積・サンプル依頼Workflow",
    "version": 1,
    "nodes": [
      {"code":"REQUEST_CREATED","name":"見積・サンプル依頼作成済","initial":true,"terminal":false,"displayOrder":10},
      {"code":"PURCHASE_ORDER_CREATED","name":"製品発注書作成済","initial":false,"terminal":true,"displayOrder":20}
    ],
    "transitions": [
      {"code":"CREATE_PURCHASE_ORDER","name":"製品発注書作成","from":"REQUEST_CREATED","to":"PURCHASE_ORDER_CREATED","handlerKey":"CREATE_PURCHASE_ORDER_FROM_SAMPLE"}
    ]
  },
  {
    "businessType": "PURCHASE_ORDER",
    "workflowCode": "PURCHASE_ORDER_PROCESSING",
    "name": "製品発注Workflow",
    "version": 1,
    "nodes": [
      {"code":"ORDER_CREATED","name":"発注作成済","initial":true,"terminal":false,"displayOrder":10},
      {"code":"ORDER_APPROVED","name":"発注承認済","initial":false,"terminal":false,"displayOrder":20},
      {"code":"PROCESSING_INSTRUCTION","name":"加工指示作成済","initial":false,"terminal":true,"displayOrder":30}
    ],
    "transitions": [
      {"code":"APPROVE_ORDER","name":"発注承認","from":"ORDER_CREATED","to":"ORDER_APPROVED","handlerKey":"APPROVE_PURCHASE_ORDER"},
      {"code":"CREATE_PROCESSING_INSTRUCTION","name":"加工指示作成","from":"ORDER_APPROVED","to":"PROCESSING_INSTRUCTION","handlerKey":"CREATE_PROCESSING_INSTRUCTION"}
    ]
  },
  {
    "businessType": "PROCESSING_INSTRUCTION",
    "workflowCode": "PROCESSING_INSTRUCTION_PROCESSING",
    "name": "加工指示Workflow",
    "version": 1,
    "nodes": [
      {"code":"INSTRUCTION_CREATED","name":"加工指示作成済","initial":true,"terminal":false,"displayOrder":10},
      {"code":"DELIVERY_SCHEDULE_CREATED","name":"製品納品予定作成済","initial":false,"terminal":true,"displayOrder":20}
    ],
    "transitions": [
      {"code":"CREATE_DELIVERY_SCHEDULE","name":"製品納品予定作成","from":"INSTRUCTION_CREATED","to":"DELIVERY_SCHEDULE_CREATED","handlerKey":"CREATE_DELIVERY_SCHEDULE_FROM_INSTRUCTION"}
    ]
  },
  {
    "businessType": "DELIVERY_SCHEDULE",
    "workflowCode": "DELIVERY_SCHEDULE_PROCESSING",
    "name": "製品納品予定Workflow",
    "version": 1,
    "nodes": [
      {"code":"SCHEDULE_CREATED","name":"製品納品予定作成済","initial":true,"terminal":false,"displayOrder":10},
      {"code":"PRODUCTION_REPORT_CREATED","name":"生産報告作成済","initial":false,"terminal":true,"displayOrder":20}
    ],
    "transitions": [
      {"code":"CREATE_PRODUCTION_REPORT","name":"生産報告作成","from":"SCHEDULE_CREATED","to":"PRODUCTION_REPORT_CREATED","handlerKey":"CREATE_PRODUCTION_REPORT_FROM_SCHEDULE"}
    ]
  },
  {
    "businessType": "PRODUCTION_REPORT",
    "workflowCode": "PRODUCTION_REPORT_PROCESSING",
    "name": "生産報告Workflow",
    "version": 1,
    "nodes": [
      {"code":"REPORT_CREATED","name":"生産報告作成済","initial":true,"terminal":false,"displayOrder":10},
      {"code":"COMPLETED","name":"完了","initial":false,"terminal":true,"displayOrder":20}
    ],
    "transitions": [
      {"code":"COMPLETE","name":"業務完了","from":"REPORT_CREATED","to":"COMPLETED","handlerKey":"COMPLETE_PRODUCTION_REPORT"}
    ]
  }
]';

DECLARE @Handlers TABLE (HanlerKey nvarchar(150) PRIMARY KEY)
