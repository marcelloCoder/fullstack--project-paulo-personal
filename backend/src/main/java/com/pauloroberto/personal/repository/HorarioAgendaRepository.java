package com.pauloroberto.personal.repository;

import com.pauloroberto.personal.model.HorarioAgenda;
import com.pauloroberto.personal.model.HorarioAgendaId;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HorarioAgendaRepository extends JpaRepository<HorarioAgenda, HorarioAgendaId> {

    List<HorarioAgenda> findByDisponivelTrueOrderByDiaSemanaAscHorarioAsc();

    List<HorarioAgenda> findAllByOrderByDiaSemanaAscHorarioAsc();
}
