package com.aipam.controller;

import com.aipam.entity.ReviewReport;
import com.aipam.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @GetMapping
    public List<ReviewReport> list() {
        return reviewService.getAllReports();
    }

    @GetMapping("/latest")
    public ReviewReport latest() {
        ReviewReport report = reviewService.getLatestReport();
        if (report == null) {
            throw new RuntimeException("暂无复盘报告，请先生成");
        }
        return report;
    }

    @GetMapping("/{id}")
    public ReviewReport get(@PathVariable Long id) {
        return reviewService.getReport(id);
    }

    @PostMapping("/generate")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewReport generate() {
        return reviewService.generateWeeklyReview("MANUAL");
    }
}
