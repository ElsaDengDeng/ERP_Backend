package com.erp.online.deliveryschedule.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.erp.online.deliveryschedule.application.DeliveryScheduleDraftService;
import com.erp.online.deliveryschedule.application.DeliveryScheduleService;

@RestController
@RequestMapping("/api/deliverySchedule")
public class DeliveryScheduleController {
    private final DeliveryScheduleService service;
    private final DeliveryScheduleDraftService draftService;

    public DeliveryScheduleController(DeliveryScheduleService service, DeliveryScheduleDraftService draftService) {
        this.service = service;
        this.draftService = draftService;
    }
   
}
