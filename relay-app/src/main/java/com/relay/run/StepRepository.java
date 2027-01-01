package com.relay.run;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface StepRepository extends JpaRepository<Step, Long> {
    List<Step> findByRunIdOrderBySequence(String runId);
}