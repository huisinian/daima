package com.referral.controller;

import com.referral.common.Result;
import com.referral.service.BenchmarkService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/benchmark")
@RequiredArgsConstructor
@Api(tags = "性能基准")
@PreAuthorize("hasRole('SUPERVISOR')")
public class BenchmarkController {

    private final BenchmarkService benchmarkService;

    @GetMapping("/run")
    @ApiOperation("运行国密/TLRS/R-NSGA-III 性能基准")
    public Result<?> run() {
        return Result.success(benchmarkService.runBenchmark());
    }
}
