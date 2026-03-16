package com.shadowpinger.hostservice.service;

import com.shadowpinger.hostservice.dto.ResolutionStatsDto;
import com.shadowpinger.hostservice.model.ProviderResult;

import java.util.List;

public interface StatsCalculator {

    ResolutionStatsDto calculate(List<ProviderResult> results);
}
