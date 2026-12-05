package com.papermarket.controller;

import com.papermarket.security.SecurityAttributes;
import com.papermarket.dto.CreateDcaRequest;
import com.papermarket.service.DcaService;
import com.papermarket.dto.UpdateDcaStatusRequest;
import com.papermarket.dto.Views;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/dca")
public class DcaController {
    private final DcaService dca;

    public DcaController(DcaService dca) {
        this.dca = dca;
    }

    @GetMapping("/plans")
    public List<Views.DcaPlanView> plans(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user) {
        return dca.list(UUID.fromString(user.id()));
    }

    @PostMapping("/plans")
    public Views.DcaPlanView create(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                    @Valid @RequestBody CreateDcaRequest request) {
        return dca.create(UUID.fromString(user.id()), request);
    }

    @PostMapping("/plans/{id}/status")
    public Views.DcaPlanView setStatus(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                       @PathVariable String id,
                                       @Valid @RequestBody UpdateDcaStatusRequest request) {
        return dca.setStatus(UUID.fromString(user.id()), UUID.fromString(id), request.status);
    }

    @PostMapping("/plans/{id}/run")
    public Views.DcaPlanView runNow(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user,
                                    @PathVariable String id) {
        return dca.runNow(UUID.fromString(user.id()), UUID.fromString(id));
    }

    @GetMapping("/runs")
    public List<Views.DcaRunView> runs(@RequestAttribute(SecurityAttributes.USER_ATTR) Views.UserView user) {
        return dca.runs(UUID.fromString(user.id()));
    }
}
