package com.duoc.bff.controller;

import com.duoc.bff.dto.EventSummaryDto;
import com.duoc.bff.dto.PurchaseSummaryResponse;
import com.duoc.bff.service.BffOrchestrationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/bff/events")
@Tag(name = "BFF - Eventos y Resumen de Compra", description = "Endpoints del BFF para listar/agregar eventos y calcular resumen de compra de entradas")
public class BffEventController {

    private final BffOrchestrationService orchestrationService;

    public BffEventController(BffOrchestrationService orchestrationService) {
        this.orchestrationService = orchestrationService;
    }

    @GetMapping
    @Operation(summary = "Listar eventos disponibles (nombre, fecha, precio, cupos)")
    public ResponseEntity<List<EventSummaryDto>> listEvents(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        return ResponseEntity.ok(orchestrationService.getAvailableEvents(authorization));
    }

    @PostMapping
    @Operation(summary = "Agregar un nuevo evento disponible (Solo ROLE_ADMIN)")
    public ResponseEntity<EventSummaryDto> addEvent(
            @RequestBody Map<String, Object> request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orchestrationService.createEvent(request, authorization));
    }

    @GetMapping("/{eventCode}/summary")
    @Operation(summary = "Obtener resumen de compra: evento, cantidad de entradas, precio unitario y total")
    public ResponseEntity<PurchaseSummaryResponse> getPurchaseSummary(
            @PathVariable String eventCode,
            @RequestParam(defaultValue = "1") int quantity,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        return ResponseEntity.ok(orchestrationService.calculatePurchaseSummary(eventCode, quantity, authorization));
    }
}
