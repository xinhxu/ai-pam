package com.aipam.controller;

import com.aipam.dto.HoldingRequest;
import com.aipam.entity.Holding;
import com.aipam.service.HoldingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/holdings")
@RequiredArgsConstructor
public class HoldingController {

    private final HoldingService holdingService;

    @GetMapping
    public List<Holding> list() {
        return holdingService.getAllHoldings();
    }

    @GetMapping("/{id}")
    public Holding get(@PathVariable Long id) {
        return holdingService.getHolding(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Holding create(@Valid @RequestBody HoldingRequest request) {
        return holdingService.createHolding(request);
    }

    @PutMapping("/{id}")
    public Holding update(@PathVariable Long id, @Valid @RequestBody HoldingRequest request) {
        return holdingService.updateHolding(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        holdingService.deleteHolding(id);
    }
}
