package com.farmermanagement.loan.service;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LoanDefaultScheduler {

    private final LoanService loanService;

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        loanService.processOverdueAndDefaultedLoans();
    }

    @Scheduled(fixedDelay = 300_000, initialDelay = 60_000)
    public void refreshOverdueLoans() {
        loanService.processOverdueAndDefaultedLoans();
    }
}
