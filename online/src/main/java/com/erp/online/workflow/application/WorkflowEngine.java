package com.erp.online.workflow.application;

import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.erp.online.shared.exception.ApiBusinessException;
import com.erp.online.workflow.action.WorkflowActionHandler;
import com.erp.online.workflow.action.WorkflowActionHandlerRegistry;
import com.erp.online.workflow.domain.WorkflowAction;
import com.erp.online.workflow.domain.WorkflowConditionEvaluator;
import com.erp.online.workflow.domain.WorkflowDefinition;
import com.erp.online.workflow.domain.WorkflowExecutionContext;
import com.erp.online.workflow.domain.WorkflowHistory;
import com.erp.online.workflow.domain.WorkflowInstance;
import com.erp.online.workflow.domain.WorkflowNode;
import com.erp.online.workflow.domain.WorkflowNodePropertiesReader;
import com.erp.online.workflow.domain.WorkflowTransition;
import com.erp.online.workflow.repository.WorkflowActionRepository;
import com.erp.online.workflow.repository.WorkflowDefinitionRepository;
import com.erp.online.workflow.repository.WorkflowHistoryRepository;
import com.erp.online.workflow.repository.WorkflowInstanceRepository;
import com.erp.online.workflow.repository.WorkflowNodeRepository;
import com.erp.online.workflow.repository.WorkflowTransitionRepository;

import jakarta.transaction.Transactional;

import java.util.List;

@Service
public class WorkflowEngine {
        private static final Logger log = LoggerFactory.getLogger(WorkflowEngine.class);
        private static final int MAX_AUTO_TRANSITIONS = 20;

        private final WorkflowInstanceRepository instanceRepository;

        private final WorkflowTransitionRepository transitionRepository;

        private final WorkflowActionRepository actionRepository;

        private final WorkflowConditionEvaluator conditionEvaluator;

        private final WorkflowActionHandlerRegistry actionHandlerRegistry;

        private final WorkflowNodePropertiesReader nodePropertiesReader;

        private final WorkflowDefinitionRepository workflowDefinitionRepository;

        private final WorkflowNodeRepository workflowNodeRepository;

        private final WorkflowHistoryRepository workflowHistoryRepository;

        private final WorkflowMetadataService workflowMetadataService;

        public WorkflowEngine(WorkflowDefinitionRepository workflowDefinitionRepository,
                        WorkflowNodeRepository workflowNodeRepository,
                        WorkflowHistoryRepository workflowHistoryRepository,
                        WorkflowInstanceRepository instanceRepository,
                        WorkflowTransitionRepository transitionRepository, WorkflowActionRepository actionRepository,
                        WorkflowConditionEvaluator conditionEvaluator,
                        WorkflowActionHandlerRegistry actionHandlerRegistry,
                        WorkflowNodePropertiesReader nodePropertiesReader,
                        WorkflowMetadataService workflowMetadataService) {

                this.instanceRepository = instanceRepository;
                this.transitionRepository = transitionRepository;
                this.actionRepository = actionRepository;
                this.conditionEvaluator = conditionEvaluator;
                this.actionHandlerRegistry = actionHandlerRegistry;
                this.nodePropertiesReader = nodePropertiesReader;
                this.workflowDefinitionRepository = workflowDefinitionRepository;
                this.workflowNodeRepository = workflowNodeRepository;
                this.workflowHistoryRepository = workflowHistoryRepository;
                this.workflowMetadataService = workflowMetadataService;
        }

        @Transactional
        public WorkflowNode executeTransition(Long workflowInstanceId, String transitionCode,
                        WorkflowExecutionContext context) {
                log.info("event=workflow.transition.request instanceId={} transitionCode={} businessType={} businessId={}",
                                workflowInstanceId, transitionCode, context.businessType(), context.businessId());
                WorkflowInstance instance = loadInstance(workflowInstanceId);
                
                if (!instance.getBusinessType().equals(context.businessType())
                                || !instance.getBusinessId().equals(context.businessId())
                                || (context.workflowInstanceId() != null
                                                && !instance.getId().equals(context.workflowInstanceId()))) {
                        throw new IllegalArgumentException("Workflowと実行対象が一致しません。");
                }

                if (!"RUNNING".equals(instance.getInstanceStatus())) {
                        throw ApiBusinessException.conflict("実行中のWorkflowではありません。");
                }

                WorkflowTransition transition = transitionRepository
                                .findByWorkflowDefinition_IdAndFromNode_IdAndTransitionCodeAndActiveTrue(
                                                instance.getWorkflowDefinition().getId(),
                                                instance.getCurrentNode().getId(), transitionCode)
                                .orElseThrow(() -> new IllegalStateException("実行可能なTransitionが存在しません。" + " currentNode="
                                                + instance.getCurrentNode().getNodeCode() + ", transition="
                                                + transitionCode));

                execute(instance, transition, context);

                executeAutoTransitions(instance, context);

                return instance.getCurrentNode();

        }

        @Transactional
        public WorkflowInstance startWorkflow(String businessType, Long businessId) {
                if (businessType == null || businessType.isBlank() || businessId == null || businessId <= 0) {
                        throw new IllegalArgumentException("Workflowの業務種別と正の業務IDが必要です。");
                }
                WorkflowDefinition definition = workflowMetadataService.ensureDefinition(businessType);
                WorkflowInstance existing = instanceRepository.findByBusinessTypeAndBusinessId(businessType, businessId)
                                .orElse(null);
                if (existing != null) {
                        throw new IllegalArgumentException("Workflowは既に開始されています。" + " businessType=" + businessType
                                        + ", businessId=" + businessId);
                }

                List<WorkflowNode> initialNodes = workflowNodeRepository
                                .findByWorkflowDefinition_IdAndInitialNodeTrue(definition.getId());
                if (initialNodes.size() != 1) {
                        throw new IllegalStateException("Initial WorkflowNodeは必ず1件必要です。" + " definitionId="
                                        + definition.getId() + ", count=" + initialNodes.size());
                }
                WorkflowNode initialNode = initialNodes.getFirst();
                WorkflowInstance instance = WorkflowInstance.start(definition, initialNode, businessType, businessId);
                WorkflowInstance saved = instanceRepository.save(instance);
                log.info("event=workflow.started instanceId={} definitionId={} businessType={} businessId={} node={}",
                                saved.getId(), definition.getId(), businessType, businessId, initialNode.getNodeCode());
                return saved;
        }

        @Transactional
        public WorkflowNode executeBusinessTransition(String businessType, Long businessId, String transitionCode,
                        WorkflowExecutionContext context) {
                WorkflowInstance instance = instanceRepository.findByBusinessTypeAndBusinessId(businessType, businessId)
                                .orElseThrow(() -> new IllegalStateException("WorkflowInstanceが存在しません。"));

                return executeTransition(instance.getId(), transitionCode, context);
        }

        private void executeAutoTransitions(WorkflowInstance instance, WorkflowExecutionContext context) {
                int count = 0;
                while (nodePropertiesReader.isAutoAdvance(instance.getCurrentNode())) {
                        if (++count >= MAX_AUTO_TRANSITIONS) {
                                throw new IllegalStateException("自動Workflow Transitionが" + "上限を超えました。");
                        }

                        List<WorkflowTransition> candidates = transitionRepository
                                        .findByWorkflowDefinition_IdAndFromNode_IdAndActiveTrueOrderByPriorityAsc(
                                                        instance.getWorkflowDefinition().getId(),
                                                        instance.getCurrentNode().getId());

                        List<WorkflowTransition> executable = candidates.stream()
                                        .filter(transition -> conditionEvaluator
                                                        .evaluate(transition.getConditionExpression(), context))
                                        .toList();

                        if (executable.isEmpty()) {
                                return;
                        }

                        if (executable.size() > 1) {
                                throw new IllegalStateException("複数の自動Transitionが実行可能です。" + " Metadataを確認してください。");
                        }

                        execute(instance, executable.getFirst(), context);
                }
        }

        private void execute(WorkflowInstance instance, WorkflowTransition transition,
                        WorkflowExecutionContext context) {

                WorkflowNode currentNode = instance.getCurrentNode();
                log.info("event=workflow.transition.start instanceId={} transitionCode={} fromNode={} toNode={} businessType={} businessId={}",
                                instance.getId(), transition.getTransitionCode(), currentNode.getNodeCode(),
                                transition.getToNode().getNodeCode(), context.businessType(), context.businessId());
                if (!currentNode.getId().equals(transition.getFromNode().getId())) {
                        throw new IllegalStateException("TransitionのFromNodeと\"CurrentNodeが一致しません。");
                }

                if (!conditionEvaluator.evaluate(transition.getConditionExpression(), context)) {
                        throw new IllegalStateException("Workflow Conditionを満たしていません。");
                }

                List<WorkflowAction> actions = actionRepository
                                .findByTransition_IdAndActiveTrueOrderByExecutionOrderAsc(transition.getId());

                executeActions(actions, "BEFORE_TRANSITION", context);

                WorkflowNode nextNode = transition.getToNode();

                instance.moveTo(nextNode);

                executeActions(actions, "AFTER_TRANSITION", context);
                /*
                 * WorkflowHistory保存はここ。
                 *
                 * fromNode transition toNode executedBy
                 *
                 * を保存する。
                 */
                WorkflowHistory history = new WorkflowHistory(instance, transition, currentNode, nextNode,
                                context.executedBy(), null, null);

                workflowHistoryRepository.save(history);

                instanceRepository.save(instance);
                log.info("event=workflow.transition.applied instanceId={} transitionCode={} currentNode={} status={}",
                                instance.getId(), transition.getTransitionCode(), nextNode.getNodeCode(),
                                instance.getInstanceStatus());

        }

        private void executeActions(List<WorkflowAction> actions, String triggerType,
                        WorkflowExecutionContext context) {

                actions.stream().filter(action -> triggerType.equals(action.getTriggerType())).forEach(action -> {
                        WorkflowActionHandler handler = actionHandlerRegistry.get(action.getHandlerKey());
                        log.info("event=workflow.action.start instanceId={} actionCode={} handlerKey={} triggerType={}",
                                        context.workflowInstanceId(), action.getActionCode(), action.getHandlerKey(),
                                        triggerType);
                        handler.execute(action, context);
                        log.info("event=workflow.action.end instanceId={} actionCode={} handlerKey={}",
                                        context.workflowInstanceId(), action.getActionCode(), action.getHandlerKey());
                });
        }

        private WorkflowInstance loadInstance(Long workflowInstanceId) {
                return instanceRepository.findForUpdateById(workflowInstanceId).orElseThrow(
                                () -> ApiBusinessException.notFound("WorkflowInstanceが存在しません:" + workflowInstanceId));
        }

}
