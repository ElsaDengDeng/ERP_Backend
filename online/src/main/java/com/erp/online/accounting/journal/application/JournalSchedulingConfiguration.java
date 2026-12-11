package com.erp.online.accounting.journal.application;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

@Configuration
@EnableScheduling
@ConditionalOnProperty(name="accounting.journal.worker.enabled", havingValue="true")
public class JournalSchedulingConfiguration { }
