package com.erp.online.workflow.application;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.erp.online.workflow.application.dto.WorkflowRuntimeResponse;
import com.erp.online.workflow.domain.WorkflowInstance;
import com.erp.online.workflow.domain.WorkflowTransition;
import com.erp.online.workflow.repository.WorkflowInstanceRepository;
import com.erp.online.workflow.repository.WorkflowTransitionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class WorkflowRuntimeService {
    private static final Logger log = LoggerFactory.getLogger(WorkflowEngine.class);
    private final WorkflowInstanceRepository instanceRepository;

    private final WorkflowTransitionRepository transitionRepository;

    public WorkflowRuntimeService(
            WorkflowInstanceRepository instanceRepository,
            WorkflowTransitionRepository transitionRepository) {
        this.instanceRepository = instanceRepository;
        this.transitionRepository = transitionRepository;
    }

    @Transactional(readOnly  = true)
    public WorkflowRuntimeResponse getRuntime(
        String businessType,
        Long businessId) {
        
        log.info("getRuntime: {}, {}", businessType, businessId);
            WorkflowInstance instance = instanceRepository.findRuntimeByBusinessTypeAndBusinessId(
                    businessType,
                    businessId)
                    .orElseThrow(() -> new IllegalArgumentException("WorkflowInstanceが存在しません。"));
        // instanceの内容はLog出力
        log.info("instance: {}", instance);
        
        List<WorkflowTransition> transitions;

        if (!"RUNNING".equals(instance.getInstanceStatus()) || instance.getCurrentNode().isTerminalNode()) {
            transitions = List.of();
        } else {
            transitions = transitionRepository.findByWorkflowDefinition_IdAndFromNode_IdAndActiveTrueOrderByPriorityAsc(
                    instance.getWorkflowDefinition().getId(),
                    instance.getCurrentNode().getId());
        }

        return new WorkflowRuntimeResponse(
                instance.getId(),
                instance.getWorkflowDefinition().getWorkflowCode(),
                instance.getWorkflowDefinition().getVersionNo(),
                instance.getBusinessType(),
                instance.getBusinessId(),
                instance.getInstanceStatus(),
                new WorkflowRuntimeResponse.Node(
                    instance.getCurrentNode().getId(),
                    instance.getCurrentNode().getNodeCode(),
                    instance.getCurrentNode().getNodeName(),
                    instance.getCurrentNode().isTerminalNode()
                ),
                transitions.stream()
                    .map(transition -> 
                        new WorkflowRuntimeResponse.Transition(
                            transition.getId(),
                            transition.getTransitionCode(),
                            transition.getTransitionName()
                        )
                    )
                    .toList()
            
            );
        
    }
}
