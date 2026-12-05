package com.papermarket.service;

import com.papermarket.dto.CreateDcaRequest;
import com.papermarket.dto.Views;

import java.util.List;
import java.util.UUID;

public interface DcaService {
    Views.DcaPlanView create(UUID userId, CreateDcaRequest input);

    List<Views.DcaPlanView> list(UUID userId);

    Views.DcaPlanView setStatus(UUID userId, UUID id, String status);

    Views.DcaPlanView runNow(UUID userId, UUID id);

    List<Views.DcaRunView> runs(UUID userId);

    void tick();
}
