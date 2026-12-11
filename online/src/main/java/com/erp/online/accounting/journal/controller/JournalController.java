package com.erp.online.accounting.journal.controller;

import java.security.Principal;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.erp.online.accounting.journal.application.dto.JournalModels.*;
import com.erp.online.accounting.journal.application.JournalPostingWorker;
import com.erp.online.accounting.journal.application.JournalService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/accounting/journals")
public class JournalController {
    private final JournalService service;
    private final JournalPostingWorker worker;

    public JournalController(JournalService service, JournalPostingWorker worker) {
        this.service = service;
        this.worker = worker;
    }

    private String actor(Principal principal) {
        if (principal == null)
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "認証が必要です。");
        return principal.getName();
    }

    @GetMapping
    public PageView<Summary> list(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size, Principal principal) {
        return service.findAll(page, size, actor(principal));
    }

    @GetMapping("/{id}")
    public View get(@PathVariable long id, Principal p) {
        return service.findById(id, actor(p));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public View create(@Valid @RequestBody Draft r, Principal p) {
        return service.createDraft(r, actor(p), UUID.randomUUID());
    }

    @PutMapping("/{id}")
    public View update(@PathVariable long id, @Valid @RequestBody Update r, Principal p) {
        return service.updateDraft(id, r, actor(p));
    }

    @PostMapping("/{id}/simulate")
    public Simulation simulate(@PathVariable long id, @Valid @RequestBody Action r, Principal p) {
        return service.simulate(id, r, actor(p));
    }

    @PostMapping("/{id}/submit")
    public View submit(@PathVariable long id, @Valid @RequestBody Action r, Principal p) {
        return service.submit(id, r, actor(p));
    }

    @PostMapping("/{id}/approve")
    public View approve(@PathVariable long id, @Valid @RequestBody Action r, Principal p) {
        return service.approve(id, r, actor(p));
    }

    @PostMapping("/{id}/reject")
    public View reject(@PathVariable long id, @Valid @RequestBody Action r, Principal p) {
        return service.reject(id, r, actor(p));
    }

    @PostMapping("/{id}/withdraw")
    public View withdraw(@PathVariable long id, @Valid @RequestBody Action r, Principal p) {
        return service.withdraw(id, r, actor(p));
    }

    @PostMapping("/{id}/post")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public EventView post(@PathVariable long id, @Valid @RequestBody PostRequest r, Principal p) {
        return service.requestPosting(id, r, actor(p));
    }

    @PostMapping("/{id}/reverse")
    @ResponseStatus(HttpStatus.CREATED)
    public View reverse(@PathVariable long id, @Valid @RequestBody Reverse r, Principal p) {
        return service.reverse(id, r, actor(p));
    }

    @PutMapping("/{id}/reversal")
    public View updateReversal(@PathVariable long id, @Valid @RequestBody Reverse r, Principal p) {
        return service.updateReversal(id, r, actor(p));
    }

    @GetMapping("/{id}/reversal")
    public View reversal(@PathVariable long id, Principal p) {
        return service.findReversal(id, actor(p));
    }

    @GetMapping("/events/{eventId}")
    public EventView event(@PathVariable long eventId, Principal p) {
        return service.event(eventId, actor(p));
    }

    @PostMapping("/events/{eventId}/retry")
    public EventView retry(@PathVariable long eventId, @Valid @RequestBody Action r, Principal p) {
        service.authorizeRetry(eventId, r, actor(p));
        return worker.process(eventId);
    }

}
