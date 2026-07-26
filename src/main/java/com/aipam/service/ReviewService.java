package com.aipam.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class ReviewService {

    public void generateWeeklyReview(String triggerType) {
        log.info("ReviewService 待实现，triggerType={}", triggerType);
    }
}
