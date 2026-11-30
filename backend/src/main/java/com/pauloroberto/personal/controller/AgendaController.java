package com.pauloroberto.personal.controller;

import com.pauloroberto.personal.dto.HorarioAgendaResponse;
import com.pauloroberto.personal.service.AgendaService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/agenda")
public class AgendaController {

    private final AgendaService agendaService;

    public AgendaController(AgendaService agendaService) {
        this.agendaService = agendaService;
    }

    @GetMapping
    public List<HorarioAgendaResponse> listarDisponiveis() {
        return agendaService.listarDisponiveis();
    }
}
