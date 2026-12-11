# metadata_Create.sql ER 図

SQL の CREATE TABLE と FOREIGN KEY に基づく図。PK は主キー、FK は外部キー。NULL 許容は nullable、NOT NULL は required と表記。複合 UNIQUE・CHECK・DEFAULT・索引は図から省略しています。SQL の列名をそのまま使用しています。

```mermaid
erDiagram
    F_ValidationDefinition {
        BIGINT ValidationDefinition_ID PK "required"
        NVARCHAR(100) ValidationDefinition_Code "required"
        NVARCHAR(200) ValidationDefinition_Name "required"
        NVARCHAR(MAX) LayoutDefinition_Description "nullable"
        BIT ValidationDefinition_Active "required"
        DATETIMEOFFSET ValidationDefinition_CreatedAt "required"
        DATETIMEOFFSET ValidationDefinition_UpdatedAt "required"
    }
    F_ValidationRule {
        BIGINT ValidationRule_ID PK "required"
        BIGINT ValidationDefinition_ID FK "required"
        NVARCHAR(50) ValidationRule_RuleType "required"
        INT ValidationRule_ExecutionOrder "required"
        NVARCHAR(MAX) ValidationRule_Parameters "nullable"
        NVARCHAR(100) ValidationRule_ErrorCode "required"
        NVARCHAR(500) ValidationRule_ErrorMessage "required"
        BIT ValidationRule_Active "required"
    }
    F_LayoutDefinition {
        BIGINT LayoutDefinition_ID PK "required"
        NVARCHAR(100) LayoutDefinition_LayoutCode "required"
        NVARCHAR(200) LayoutDefinition_LayoutName "required"
        NVARCHAR(100) LayoutDefinition_BusinessType "required"
        INT LayoutDefinition_VersionNo "required"
        BIT LayoutDefinition_Active "required"
        NVARCHAR(MAX) LayoutDefinition_Description "nullable"
        DATETIMEOFFSET LayoutDefinition_CreatedAt "required"
        DATETIMEOFFSET LayoutDefinition_UpdatedAt "required"
    }
    F_LayoutNode {
        BIGINT LayoutNode_ID PK "required"
        BIGINT LayoutDefinition_ID FK "required"
        BIGINT LayoutNode_ParentLayoutNodeId FK "nullable"
        NVARCHAR(100) LayoutNode_Key "required"
        NVARCHAR(30) LayoutNode_Type "required"
        INT LayoutNode_DisplayOrder "required"
        NVARCHAR(300) LayoutNode_CssClass "nullable"
        NVARCHAR(MAX) LayoutNode_Properties "nullable"
        BIT LayoutNode_Active "required"
    }
    F_FieldDefinition {
        BIGINT FieldDefinition_ID PK "required"
        BIGINT LayoutDefinition_ID FK "required"
        BIGINT LayoutNode_ID FK "nullable"
        NVARCHAR(100) FieldDefinition_FieldKey "required"
        NVARCHAR(200) FieldDefinition_FieldName "required"
        NVARCHAR(300) FieldDefinition_BindingPath "required"
        NVARCHAR(30) FieldDefinition_DataType "required"
        NVARCHAR(30) FieldDefinition_InputMode "required"
        NVARCHAR(30) FieldDefinition_HighlightType "required"
        BIGINT ValidationDefinition_ID FK "nullable"
        BIT FieldDefinition_Visible "required"
        INT FieldDefinition_DisplayOrder "required"
        NVARCHAR(500) FieldDefinition_Properties "nullable"
    }
    F_WorkflowDefinition {
        BIGINT WorkflowDefinition_ID PK "required"
        NVARCHAR(100) WorkflowDefinition_WorkflowCode "required"
        NVARCHAR(200) WorkflowDefinition_WorkflowName "required"
        NVARCHAR(100) WorkflowDefinition_BusinessType "required"
        INT WorkflowDefinition_VersionNo "required"
        BIT WorkflowDefinition_Active "required"
        NVARCHAR(MAX) LayoutDefinition_Description "nullable"
        DATETIMEOFFSET WorkflowDefinition_CreatedAt "required"
        DATETIMEOFFSET WorkflowDefinition_UpdatedAt "required"
    }
    F_WorkflowNode {
        BIGINT WorkflowNode_ID PK "required"
        BIGINT WorkflowDefinition_ID FK "required"
        NVARCHAR(100) WorkflowNode_NodeCode "required"
        NVARCHAR(200) WorkflowNode_NodeName "required"
        NVARCHAR(30) WorkflowNode_NodeType "required"
        BIT WorkflowNode_InitialNode "required"
        BIT WorkflowNode_TerminalNode "required"
        INT WorkflowNode_DisplayOrder "required"
        NVARCHAR(MAX) WorkflowNode_Properties "nullable"
    }
    F_WorkflowTransition {
        BIGINT WorkflowTransition_ID PK "required"
        BIGINT WorkflowDefinition_ID FK "required"
        NVARCHAR(100) WorkflowTransition_Code "required"
        BIGINT WorkflowTransition_FromNodeId FK "required"
        BIGINT WorkflowTransition_ToNodeId FK "required"
        NVARCHAR(200) WorkflowTransition_TransitionName "required"
        NVARCHAR(MAX) WorkflowTransition_ConditionExpression "nullable"
        INT Priority "required"
        BIT WorkflowTransition_Active "required"
    }
    F_WorkflowAction {
        BIGINT WorkflowAction_ID PK "required"
        BIGINT WorkflowDefinition_ID FK "required"
        BIGINT WorkflowTransition_ID FK "nullable"
        BIGINT WorkflowNode_ID FK "nullable"
        NVARCHAR(100) WorkflowAction_ActionCode "required"
        NVARCHAR(50) WorkflowAction_ActionType "required"
        NVARCHAR(30) WorkflowAction_TriggerType "required"
        INT WorkflowAction_ExecutionOrder "required"
        NVARCHAR(150) WorkflowAction_HandlerKey "required"
        NVARCHAR(MAX) WorkflowAction_Parameters "nullable"
        BIT WorkflowAction_Active "required"
    }
    F_WorkflowInstance {
        BIGINT WorkflowInstance_ID PK "required"
        BIGINT WorkflowDefinition_ID FK "required"
        BIGINT CurrentNode_ID FK "required"
        NVARCHAR(100) WorkflowInstance_BusinessType "required"
        BIGINT WorkflowInstance_BusinessId "required"
        NVARCHAR(30) WorkflowInstance_InstanceStatus "required"
        DATETIMEOFFSET WorkflowInstance_StartedAt "required"
        DATETIMEOFFSET WorkflowInstance_CompletedAt "nullable"
        BIGINT WorkflowInstance_LockVersion "required"
    }
    F_WorkflowHistory {
        BIGINT WorkflowHistory_ID PK "required"
        BIGINT WorkflowInstance_ID FK "required"
        BIGINT WorkflowTransition_ID FK "nullable"
        BIGINT FromNode_ID FK "required"
        BIGINT ToNode_ID FK "required"
        NVARCHAR(100) WorkflowHistory_ExecutedBy "required"
        DATETIMEOFFSET WorkflowHistory_xecutedAt "required"
        NVARCHAR(MAX) WorkflowHistory_Comment "nullable"
        NVARCHAR(MAX) WorkflowHistory_ContextData "nullable"
    }
    F_ValidationDefinition ||..o{ F_ValidationRule : "ValidationDefinition_ID"
    F_LayoutDefinition ||..o{ F_LayoutNode : "LayoutDefinition_ID"
    F_LayoutNode |o..o{ F_LayoutNode : "LayoutNode_ParentLayoutNodeId"
    F_LayoutDefinition ||..o{ F_FieldDefinition : "LayoutDefinition_ID"
    F_LayoutNode |o..o{ F_FieldDefinition : "LayoutNode_ID"
    F_ValidationDefinition |o..o{ F_FieldDefinition : "ValidationDefinition_ID"
    F_WorkflowDefinition ||..o{ F_WorkflowNode : "WorkflowDefinition_ID"
    F_WorkflowDefinition ||..o{ F_WorkflowTransition : "WorkflowDefinition_ID"
    F_WorkflowNode ||..o{ F_WorkflowTransition : "WorkflowTransition_FromNodeId"
    F_WorkflowNode ||..o{ F_WorkflowTransition : "WorkflowTransition_ToNodeId"
    F_WorkflowDefinition ||..o{ F_WorkflowAction : "WorkflowDefinition_ID"
    F_WorkflowTransition |o..o{ F_WorkflowAction : "WorkflowTransition_ID"
    F_WorkflowNode |o..o{ F_WorkflowAction : "WorkflowNode_ID"
    F_WorkflowDefinition ||..o{ F_WorkflowInstance : "WorkflowDefinition_ID"
    F_WorkflowNode ||..o{ F_WorkflowInstance : "CurrentNode_ID"
    F_WorkflowInstance ||..o{ F_WorkflowHistory : "WorkflowInstance_ID"
    F_WorkflowTransition |o..o{ F_WorkflowHistory : "WorkflowTransition_ID"
    F_WorkflowNode ||..o{ F_WorkflowHistory : "FromNode_ID"
    F_WorkflowNode ||..o{ F_WorkflowHistory : "ToNode_ID"
```

F_WorkflowAction は WorkflowTransition_ID または WorkflowNode_ID の少なくとも一方が必要です。両方の指定も許可されています。
F_WorkflowInstance の BusinessType / BusinessId に外部キーは定義されていないため、業務テーブルへの関係は描いていません。
F_ValidationDefinition と F_WorkflowDefinition の LayoutDefinition_Description、および F_WorkflowHistory の WorkflowHistory_xecutedAt は、SQL にある名前をそのまま記載しています。
