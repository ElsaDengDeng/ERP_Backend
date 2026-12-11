package com.erp.online.workflow.application;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import tools.jackson.databind.ObjectMapper;

/** Versioned document workflow templates; codes and stages are deployment data. */
@Component
public class WorkflowTemplateCatalog {
    private final Map<String, Template> templates;

    public WorkflowTemplateCatalog(ObjectMapper mapper) throws IOException {
        try (var input = new ClassPathResource("workflow/document-workflows.json").getInputStream()) {
            templates = Arrays.stream(mapper.readValue(input, Template[].class))
                    .peek(WorkflowTemplateCatalog::validate)
                    .collect(Collectors.toUnmodifiableMap(Template::businessType, Function.identity()));
        }
    }

    public Template require(String businessType) {
        Template template = templates.get(businessType);
        if (template == null) {
            throw new IllegalStateException("Workflow定義も登録用テンプレートも存在しません。 businessType=" + businessType);
        }
        return template;
    }

    static void validate(Template template) {
        if (template == null || blank(template.businessType()) || blank(template.workflowCode())
                || blank(template.name()) || template.version() < 1 || template.nodes() == null
                || template.transitions() == null || template.businessType().length() > 100
                || template.workflowCode().length() > 100) {
            throw new IllegalArgumentException("Workflowテンプレートの基本設定が不正です。");
        }
        var nodes = template.nodes().stream().collect(Collectors.toMap(Node::code, Function.identity()));
        if (template.nodes().stream().filter(Node::initial).count() != 1
                || template.nodes().stream().noneMatch(Node::terminal)) {
            throw new IllegalArgumentException("初期工程1件と終端工程が必要です: " + template.businessType());
        }
        var transitions = new HashSet<String>();
        for (var node : template.nodes()) {
            if (blank(node.code()) || blank(node.name()) || node.displayOrder() < 0
                    || (node.initial() && node.terminal())) {
                throw new IllegalArgumentException("Workflow工程が不正です: " + template.businessType());
            }
        }
        for (var transition : template.transitions()) {
            if (blank(transition.code()) || blank(transition.name()) || blank(transition.handlerKey())
                    || !transitions.add(transition.code()) || !nodes.containsKey(transition.from())
                    || !nodes.containsKey(transition.to()) || transition.from().equals(transition.to())
                    || nodes.get(transition.from()).terminal()) {
                throw new IllegalArgumentException("Workflow遷移が不正です: " + template.businessType());
            }
        }
        // Every stage must be reachable and must have a path to an end stage.
        var reachable = new HashSet<String>();
        reachable.add(template.nodes().stream().filter(Node::initial).findFirst().orElseThrow().code());
        var ending = template.nodes().stream().filter(Node::terminal).map(Node::code)
                .collect(Collectors.toSet());
        boolean changed;
        do {
            changed = false;
            for (var edge : template.transitions()) {
                if (reachable.contains(edge.from())) changed |= reachable.add(edge.to());
                if (ending.contains(edge.to())) changed |= ending.add(edge.from());
            }
        } while (changed);
        if (!reachable.containsAll(nodes.keySet()) || !ending.containsAll(nodes.keySet())) {
            throw new IllegalArgumentException("到達不能、または完了できない工程があります: " + template.businessType());
        }
    }

    private static boolean blank(String value) { return value == null || value.isBlank(); }

    public record Template(String businessType, String workflowCode, String name, int version,
            List<Node> nodes, List<Transition> transitions) { }
    public record Node(String code, String name, boolean initial, boolean terminal, int displayOrder) { }
    public record Transition(String code, String name, String from, String to, String handlerKey) { }
}
