package com.shadowpinger.hostservice.controller;

import com.shadowpinger.hostservice.dto.AdminResolveForm;
import com.shadowpinger.hostservice.dto.AdminBulkResolveForm;
import com.shadowpinger.hostservice.dto.AdminAsnScanForm;
import com.shadowpinger.hostservice.dto.BulkTargetIpLookupResponse;
import com.shadowpinger.hostservice.dto.AsnScanRequest;
import com.shadowpinger.hostservice.dto.AsnScanSubnetAnalyticsView;
import com.shadowpinger.hostservice.dto.IpAddressAnalyticsView;
import com.shadowpinger.hostservice.dto.IpCountrySummaryRow;
import com.shadowpinger.hostservice.dto.SubnetDetailView;
import com.shadowpinger.hostservice.dto.TargetIpLookupRequest;
import com.shadowpinger.hostservice.service.AsnScanService;
import com.shadowpinger.hostservice.model.ProviderGroup;
import com.shadowpinger.hostservice.service.IpRegionResolveService;
import com.shadowpinger.hostservice.service.ObservationQueryService;
import com.shadowpinger.hostservice.service.TargetExpansionService;
import com.shadowpinger.hostservice.util.ChartDataBuilder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

@Controller
@RequestMapping("/admin/ip-region")
public class AdminController {

    private final IpRegionResolveService resolveService;
    private final AsnScanService asnScanService;
    private final ObservationQueryService observationQueryService;
    private final TargetExpansionService targetExpansionService;
    private final ChartDataBuilder chartDataBuilder;

    public AdminController(IpRegionResolveService resolveService,
                           AsnScanService asnScanService,
                           ObservationQueryService observationQueryService,
                           TargetExpansionService targetExpansionService,
                           ChartDataBuilder chartDataBuilder) {
        this.resolveService = resolveService;
        this.asnScanService = asnScanService;
        this.observationQueryService = observationQueryService;
        this.targetExpansionService = targetExpansionService;
        this.chartDataBuilder = chartDataBuilder;
    }

    @GetMapping
    public Mono<String> dashboard(@RequestParam(required = false) String subnetCountry,
                                  @RequestParam(required = false) String subnetSort,
                                  @RequestParam(required = false) String subnetPreset,
                                  @RequestParam(required = false) String scanCountry,
                                  @RequestParam(required = false) String scanSort,
                                  @RequestParam(required = false) String scanPreset,
                                  @RequestParam(required = false) String recentScanSort,
                                  Model model) {
        return Mono.fromCallable(() -> {
                    populateBase(model);
                    model.addAttribute("form", new AdminResolveForm());
                    model.addAttribute("bulkForm", new AdminBulkResolveForm());
                    model.addAttribute("asnScanForm", new AdminAsnScanForm());
                    model.addAttribute("latestResponse", null);
                    model.addAttribute("latestBulkResponse", null);
                    populateDashboardData(model, subnetCountry, subnetSort, subnetPreset, scanCountry, scanSort, scanPreset, recentScanSort);
                    model.addAttribute("asnChartJson", chartDataBuilder.toJson(Map.of()));
                    model.addAttribute("countryChartJson", chartDataBuilder.toJson(Map.of()));
                    return "admin/dashboard";
                })
                .subscribeOn(Schedulers.boundedElastic());
    }

    @PostMapping("/resolve")
    public Mono<String> resolve(@ModelAttribute("form") AdminResolveForm form, Model model) {
        return Mono.fromRunnable(() -> populateBase(model))
                .subscribeOn(Schedulers.boundedElastic())
                .then(resolveService.resolve(toRequest(form)))
                .map(response -> {
                    model.addAttribute("form", form);
                    model.addAttribute("bulkForm", new AdminBulkResolveForm());
                    model.addAttribute("asnScanForm", new AdminAsnScanForm());
                    model.addAttribute("latestResponse", response);
                    model.addAttribute("latestBulkResponse", null);
                    populateDashboardData(model, null, null, null, null, null, null, null);
                    model.addAttribute("asnChartJson", chartDataBuilder.toJson(asnDistribution()));
                    model.addAttribute("countryChartJson", chartDataBuilder.toJson(countryDistribution()));
                    return "admin/dashboard";
                });
    }

    @PostMapping("/resolve-bulk")
    public Mono<String> resolveBulk(@ModelAttribute("bulkForm") AdminBulkResolveForm form, Model model) {
        return Mono.fromRunnable(() -> populateBase(model))
                .subscribeOn(Schedulers.boundedElastic())
                .then(Mono.fromCallable(() -> parseTargets(form.getTargets()))
                        .subscribeOn(Schedulers.boundedElastic()))
                .flatMap(targets -> Mono.fromCallable(() -> targetExpansionService.expand(targets))
                        .subscribeOn(Schedulers.boundedElastic()))
                .flatMap(expanded -> reactor.core.publisher.Flux.fromIterable(expanded)
                        .concatMap(target -> resolveService.resolve(toRequest(form, target)))
                        .collectList()
                        .map(results -> new BulkTargetIpLookupResponse(parseTargets(form.getTargets()).size(), expanded.size(), results)))
                .map(response -> {
                    model.addAttribute("form", new AdminResolveForm());
                    model.addAttribute("bulkForm", form);
                    model.addAttribute("asnScanForm", new AdminAsnScanForm());
                    model.addAttribute("latestResponse", null);
                    model.addAttribute("latestBulkResponse", response);
                    populateDashboardData(model, null, null, null, null, null, null, null);
                    model.addAttribute("asnChartJson", chartDataBuilder.toJson(asnDistribution()));
                    model.addAttribute("countryChartJson", chartDataBuilder.toJson(countryDistribution()));
                    return "admin/dashboard";
                });
    }

    @PostMapping("/asn-scan")
    public Mono<String> scanAsn(@ModelAttribute("asnScanForm") AdminAsnScanForm form, Model model) {
        return Mono.fromRunnable(() -> populateBase(model))
                .subscribeOn(Schedulers.boundedElastic())
                .then(asnScanService.scan(toRequest(form)))
                .map(response -> {
                    var rows = filterAndSortAsnScanRows(buildAsnScanRows(response), null, null, null);
                    model.addAttribute("form", new AdminResolveForm());
                    model.addAttribute("bulkForm", new AdminBulkResolveForm());
                    model.addAttribute("asnScanForm", form);
                    model.addAttribute("latestResponse", null);
                    model.addAttribute("latestBulkResponse", null);
                    model.addAttribute("latestAsnScan", response);
                    model.addAttribute("latestAsnScanRows", rows);
                    populateDashboardData(model, null, null, null, null, null, null, null);
                    model.addAttribute("latestAsnScan", response);
                    model.addAttribute("latestAsnScanRows", rows);
                    model.addAttribute("asnChartJson", chartDataBuilder.toJson(asnDistribution()));
                    model.addAttribute("countryChartJson", chartDataBuilder.toJson(countryDistribution()));
                    return "admin/dashboard";
                });
    }

    @GetMapping("/subnets")
    public Mono<String> subnets(@RequestParam(required = false) String asn,
                          @RequestParam(required = false) String subnet,
                          @RequestParam(required = false) String ip,
                          @RequestParam(required = false) String country,
                          @RequestParam(required = false) String sort,
                          Model model) {
        return Mono.fromCallable(() -> {
                    populateBase(model);
                    var subnets = filterAndSortSubnets(observationQueryService.searchSubnetAggregates(asn, subnet, ip), country, sort, null);
                    model.addAttribute("subnets", subnets);
                    model.addAttribute("asnFilter", asn);
                    model.addAttribute("subnetFilter", subnet);
                    model.addAttribute("ipFilter", ip);
                    model.addAttribute("countryFilter", country);
                    model.addAttribute("sortFilter", sort);
                    model.addAttribute("asnChartJson", chartDataBuilder.toJson(chartDataBuilder.top(asnDistribution(), 10)));
                    model.addAttribute("countryChartJson", chartDataBuilder.toJson(chartDataBuilder.top(countryDistribution(), 10)));
                    return "admin/subnets";
                })
                .subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping("/subnets/{asn}/{subnetToken}")
    public Mono<String> subnetDetail(@PathVariable String asn,
                               @PathVariable String subnetToken,
                               Model model) {
        return Mono.fromCallable(() -> {
                    populateBase(model);
                    String subnet = decodeSubnet(subnetToken);
                    SubnetDetailView detail = observationQueryService.getSubnetDetail(asn, subnet);
                    model.addAttribute("detail", detail);
                    model.addAttribute("serviceChartJson", chartDataBuilder.toJson(detail.serviceDistribution()));
                    model.addAttribute("countryChartJson", chartDataBuilder.toJson(detail.countryDistribution()));
                    return "admin/subnet-detail";
                })
                .subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping("/ips/{ipToken}")
    public Mono<String> ipDetail(@PathVariable String ipToken, Model model) {
        return Mono.fromCallable(() -> {
                    populateBase(model);
                    String ip = decodeValue(ipToken);
                    IpAddressAnalyticsView detail = observationQueryService.getIpAnalytics(ip);
                    model.addAttribute("detail", detail);
                    model.addAttribute("latestIpObservation", detail.observations().isEmpty() ? null : detail.observations().getFirst());
                    model.addAttribute("ipCountryRows", buildIpCountryRows(detail));
                    model.addAttribute("countryChartJson", chartDataBuilder.toJson(chartDataBuilder.top(detail.countryDistribution(), 12)));
                    model.addAttribute("serviceChartJson", chartDataBuilder.toJson(chartDataBuilder.top(detail.serviceDistribution(), 12)));
                    return "admin/ip-detail";
                })
                .subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping("/observations")
    public Mono<String> observations(@RequestParam(required = false) String asn,
                               @RequestParam(required = false) String subnet,
                               @RequestParam(required = false) String ip,
                               @RequestParam(required = false) String country,
                               @RequestParam(required = false) String sort,
                               Model model) {
        return Mono.fromCallable(() -> {
                    populateBase(model);
                    model.addAttribute("observations", filterAndSortObservations(observationQueryService.searchObservations(asn, subnet, ip), country, sort));
                    model.addAttribute("asnFilter", asn);
                    model.addAttribute("subnetFilter", subnet);
                    model.addAttribute("ipFilter", ip);
                    model.addAttribute("countryFilter", country);
                    model.addAttribute("sortFilter", sort);
                    return "admin/observations";
                })
                .subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping("/resolve-history")
    public Mono<String> resolveHistory(@RequestParam(required = false) String asn,
                                       @RequestParam(required = false) String subnet,
                                       @RequestParam(required = false) String country,
                                       @RequestParam(required = false) String sort,
                                       Model model) {
        return Mono.fromCallable(() -> {
                    populateBase(model);
                    model.addAttribute("history", filterAndSortHistory(observationQueryService.searchResolveHistory(asn, subnet), country, sort));
                    model.addAttribute("asnFilter", asn);
                    model.addAttribute("subnetFilter", subnet);
                    model.addAttribute("countryFilter", country);
                    model.addAttribute("sortFilter", sort);
                    return "admin/resolve-history";
                })
                .subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping("/asn-scans/{id}")
    public Mono<String> asnScanDetail(@PathVariable Long id,
                                      @RequestParam(required = false) String country,
                                      @RequestParam(required = false) String sort,
                                      @RequestParam(required = false) String preset,
                                      Model model) {
        return Mono.fromCallable(() -> {
                    populateBase(model);
                    var scan = asnScanService.getScan(id);
                    model.addAttribute("scan", scan);
                    model.addAttribute("scanRows", filterAndSortAsnScanRows(buildAsnScanRows(scan), country, sort, preset));
                    model.addAttribute("countryFilter", country);
                    model.addAttribute("sortFilter", sort);
                    model.addAttribute("presetFilter", preset);
                    return "admin/asn-scan-detail";
                })
                .subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping("/asn-scans/{id}/analytics")
    public Mono<String> asnScanAnalytics(@PathVariable Long id,
                                         @RequestParam(required = false) String country,
                                         @RequestParam(required = false) String sort,
                                         @RequestParam(required = false) String preset,
                                         Model model) {
        return Mono.fromCallable(() -> {
                    populateBase(model);
                    var scan = asnScanService.getScan(id);
                    var rows = filterAndSortAsnScanRows(buildAsnScanRows(scan), country, sort, preset);
                    model.addAttribute("scan", scan);
                    model.addAttribute("analyticsRows", rows);
                    model.addAttribute("countryFilter", country);
                    model.addAttribute("sortFilter", sort);
                    model.addAttribute("presetFilter", preset);
                    model.addAttribute("countryChartJson", chartDataBuilder.toJson(chartDataBuilder.top(countryDistribution(scan), 12)));
                    model.addAttribute("statusChartJson", chartDataBuilder.toJson(statusDistribution(scan)));
                    return "admin/asn-scan-analytics";
                })
                .subscribeOn(Schedulers.boundedElastic());
    }

    @ModelAttribute("subnetLinkEncoder")
    public java.util.function.Function<String, String> subnetLinkEncoder() {
        return subnet -> Base64.getUrlEncoder().withoutPadding().encodeToString(subnet.getBytes(StandardCharsets.UTF_8));
    }

    @ModelAttribute("ipLinkEncoder")
    public java.util.function.Function<String, String> ipLinkEncoder() {
        return value -> Base64.getUrlEncoder().withoutPadding().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private void populateBase(Model model) {
        model.addAttribute("navSection", "ip-region");
        model.addAttribute("totalSubnets", observationQueryService.getSubnetAggregates().size());
        model.addAttribute("totalObservations", observationQueryService.getRecentObservations().size());
        model.addAttribute("historyCount", observationQueryService.getResolveHistory().size());
    }

    private void populateDashboardData(Model model,
                                       String subnetCountry,
                                       String subnetSort,
                                       String subnetPreset,
                                       String scanCountry,
                                       String scanSort,
                                       String scanPreset,
                                       String recentScanSort) {
        var dashboardSubnets = filterAndSortSubnets(observationQueryService.getSubnetAggregates(), subnetCountry, subnetSort, subnetPreset)
                .stream()
                .limit(10)
                .toList();
        var recentAsnScans = sortRecentAsnScans(asnScanService.getRecentScans(), recentScanSort)
                .stream()
                .limit(10)
                .toList();
        model.addAttribute("dashboardSubnets", dashboardSubnets);
        model.addAttribute("dashboardHistory", observationQueryService.getResolveHistory().stream().limit(10).toList());
        model.addAttribute("recentAsnScans", recentAsnScans);
        model.addAttribute("dashboardSubnetCountryFilter", subnetCountry);
        model.addAttribute("dashboardSubnetSortFilter", subnetSort);
        model.addAttribute("dashboardSubnetPresetFilter", subnetPreset);
        model.addAttribute("dashboardScanCountryFilter", scanCountry);
        model.addAttribute("dashboardScanSortFilter", scanSort);
        model.addAttribute("dashboardScanPresetFilter", scanPreset);
        model.addAttribute("dashboardRecentScanSortFilter", recentScanSort);
        if (recentAsnScans.isEmpty()) {
            model.addAttribute("latestAsnScan", model.getAttribute("latestAsnScan"));
            model.addAttribute("latestAsnScanRows", model.getAttribute("latestAsnScanRows"));
            return;
        }
        var latestAsnScan = recentAsnScans.getFirst();
        if (model.getAttribute("latestAsnScan") == null) {
            model.addAttribute("latestAsnScan", latestAsnScan);
        }
        if (model.getAttribute("latestAsnScanRows") == null) {
            model.addAttribute("latestAsnScanRows", filterAndSortAsnScanRows(buildAsnScanRows(latestAsnScan), scanCountry, scanSort, scanPreset));
        }
    }

    private Map<String, Long> countryDistribution(com.shadowpinger.hostservice.dto.AsnScanExecutionView scan) {
        Map<String, Long> result = new LinkedHashMap<>();
        for (var probe : scan.probes()) {
            observationQueryService.searchObservations(null, null, probe.sampleIp()).stream()
                    .flatMap(observation -> observation.providers().stream())
                    .filter(provider -> provider.countryCode() != null && !provider.countryCode().isBlank())
                    .forEach(provider -> result.merge(provider.countryCode(), 1L, Long::sum));
        }
        return result;
    }

    private Map<String, Long> statusDistribution(com.shadowpinger.hostservice.dto.AsnScanExecutionView scan) {
        Map<String, Long> result = new LinkedHashMap<>();
        scan.probes().forEach(probe -> result.merge(probe.status(), 1L, Long::sum));
        return result;
    }

    private List<AsnScanSubnetAnalyticsView> buildAsnScanRows(com.shadowpinger.hostservice.dto.AsnScanExecutionView scan) {
        return scan.probes().stream()
                .map(probe -> {
                    Map<String, Long> hits = new LinkedHashMap<>();
                    observationQueryService.searchObservations(null, null, probe.sampleIp()).stream()
                            .flatMap(observation -> observation.providers().stream())
                            .filter(provider -> provider.countryCode() != null && !provider.countryCode().isBlank())
                            .forEach(provider -> hits.merge(provider.countryCode(), 1L, Long::sum));
                    Map.Entry<String, Long> topCountry = hits.entrySet().stream()
                            .max(Map.Entry.comparingByValue())
                            .orElse(null);
                    long totalHits = hits.values().stream().mapToLong(Long::longValue).sum();
                    return new AsnScanSubnetAnalyticsView(
                            probe.subnet(),
                            probe.sampleIp(),
                            probe.family(),
                            probe.reachable(),
                            probe.status(),
                            topCountry == null ? null : topCountry.getKey(),
                            topCountry == null || totalHits == 0 ? 0 : (int) Math.round((topCountry.getValue() * 100.0) / totalHits),
                            topCountry == null ? 0 : topCountry.getValue(),
                            hits.size(),
                            probe.resolveExecutionId(),
                            probe.error()
                    );
                })
                .toList();
    }

    private List<IpCountrySummaryRow> buildIpCountryRows(IpAddressAnalyticsView detail) {
        long total = detail.countryDistribution().values().stream().mapToLong(Long::longValue).sum();
        return detail.countryDistribution().entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(entry -> new IpCountrySummaryRow(
                        displayCountry(entry.getKey()),
                        entry.getKey(),
                        entry.getValue(),
                        total == 0 ? "0.0%" : String.format(java.util.Locale.US, "%.1f%%", (entry.getValue() * 100.0) / total)
                ))
                .toList();
    }

    private String displayCountry(String code) {
        if (code == null || code.isBlank()) {
            return "N/A";
        }
        String name = new java.util.Locale("", code).getDisplayCountry(java.util.Locale.ENGLISH);
        return name == null || name.isBlank() ? code : name;
    }

    private List<com.shadowpinger.hostservice.dto.SubnetAggregateView> filterAndSortSubnets(List<com.shadowpinger.hostservice.dto.SubnetAggregateView> source,
                                                                                            String country,
                                                                                            String sort,
                                                                                            String preset) {
        String normalizedCountry = normalize(country);
        String normalizedSort = normalize(sort);
        String normalizedPreset = normalize(preset);
        java.util.stream.Stream<com.shadowpinger.hostservice.dto.SubnetAggregateView> stream = source.stream();
        if (normalizedCountry != null) {
            stream = stream.filter(item -> item.countryStats().stream().anyMatch(stat -> matchesCountry(stat.countryCode(), stat.countryName(), normalizedCountry)));
        }
        if (normalizedPreset != null) {
            stream = stream.filter(item -> matchesSubnetPreset(item, normalizedPreset));
        }
        java.util.Comparator<com.shadowpinger.hostservice.dto.SubnetAggregateView> comparator = switch (normalizedSort == null ? "obs_desc" : normalizedSort) {
            case "country_asc" -> java.util.Comparator.comparing(this::topCountryCode, java.util.Comparator.nullsLast(String::compareToIgnoreCase));
            case "country_desc" -> java.util.Comparator.comparing(this::topCountryCode, java.util.Comparator.nullsLast(String::compareToIgnoreCase)).reversed();
            case "asn_asc" -> java.util.Comparator.comparing(com.shadowpinger.hostservice.dto.SubnetAggregateView::asn, java.util.Comparator.nullsLast(String::compareToIgnoreCase));
            case "obs_asc" -> java.util.Comparator.comparingLong(com.shadowpinger.hostservice.dto.SubnetAggregateView::observationCount);
            case "obs_desc" -> java.util.Comparator.comparingLong(com.shadowpinger.hostservice.dto.SubnetAggregateView::observationCount).reversed();
            default -> java.util.Comparator.comparingLong(com.shadowpinger.hostservice.dto.SubnetAggregateView::observationCount).reversed();
        };
        return stream.sorted(comparator).toList();
    }

    private List<AsnScanSubnetAnalyticsView> filterAndSortAsnScanRows(List<AsnScanSubnetAnalyticsView> source,
                                                                      String country,
                                                                      String sort,
                                                                      String preset) {
        String normalizedCountry = normalize(country);
        String normalizedSort = normalize(sort);
        String normalizedPreset = normalize(preset);
        java.util.stream.Stream<AsnScanSubnetAnalyticsView> stream = source.stream();
        if (normalizedCountry != null) {
            stream = stream.filter(item -> matchesCountry(item.topCountry(), displayCountry(item.topCountry()), normalizedCountry));
        }
        if (normalizedPreset != null) {
            stream = stream.filter(item -> matchesAsnScanPreset(item, normalizedPreset));
        }
        java.util.Comparator<AsnScanSubnetAnalyticsView> comparator = switch (normalizedSort == null ? "hits_desc" : normalizedSort) {
            case "country_asc" -> java.util.Comparator.comparing(AsnScanSubnetAnalyticsView::topCountry, java.util.Comparator.nullsLast(String::compareToIgnoreCase));
            case "country_desc" -> java.util.Comparator.comparing(AsnScanSubnetAnalyticsView::topCountry, java.util.Comparator.nullsLast(String::compareToIgnoreCase)).reversed();
            case "subnet_asc" -> java.util.Comparator.comparing(AsnScanSubnetAnalyticsView::subnet, java.util.Comparator.nullsLast(String::compareToIgnoreCase));
            case "subnet_desc" -> java.util.Comparator.comparing(AsnScanSubnetAnalyticsView::subnet, java.util.Comparator.nullsLast(String::compareToIgnoreCase)).reversed();
            case "hits_asc" -> java.util.Comparator.comparingLong(AsnScanSubnetAnalyticsView::countryHits);
            case "status_asc" -> java.util.Comparator.comparing(AsnScanSubnetAnalyticsView::status, java.util.Comparator.nullsLast(String::compareToIgnoreCase));
            default -> java.util.Comparator.comparingLong(AsnScanSubnetAnalyticsView::countryHits).reversed();
        };
        return stream.sorted(comparator).toList();
    }

    private List<com.shadowpinger.hostservice.dto.IpObservationView> filterAndSortObservations(List<com.shadowpinger.hostservice.dto.IpObservationView> source,
                                                                                               String country,
                                                                                               String sort) {
        String normalizedCountry = normalize(country);
        String normalizedSort = normalize(sort);
        java.util.stream.Stream<com.shadowpinger.hostservice.dto.IpObservationView> stream = source.stream();
        if (normalizedCountry != null) {
            stream = stream.filter(item -> matchesCountry(item.preferredRegion(), null, normalizedCountry));
        }
        java.util.Comparator<com.shadowpinger.hostservice.dto.IpObservationView> comparator = switch (normalizedSort == null ? "date_desc" : normalizedSort) {
            case "country_asc" -> java.util.Comparator.comparing(com.shadowpinger.hostservice.dto.IpObservationView::preferredRegion, java.util.Comparator.nullsLast(String::compareToIgnoreCase));
            case "country_desc" -> java.util.Comparator.comparing(com.shadowpinger.hostservice.dto.IpObservationView::preferredRegion, java.util.Comparator.nullsLast(String::compareToIgnoreCase)).reversed();
            case "ip_asc" -> java.util.Comparator.comparing(com.shadowpinger.hostservice.dto.IpObservationView::ip, java.util.Comparator.nullsLast(String::compareToIgnoreCase));
            case "ip_desc" -> java.util.Comparator.comparing(com.shadowpinger.hostservice.dto.IpObservationView::ip, java.util.Comparator.nullsLast(String::compareToIgnoreCase)).reversed();
            case "date_asc" -> java.util.Comparator.comparing(com.shadowpinger.hostservice.dto.IpObservationView::resolvedAt, java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder()));
            default -> java.util.Comparator.comparing(com.shadowpinger.hostservice.dto.IpObservationView::resolvedAt, java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder()));
        };
        return stream.sorted(comparator).toList();
    }

    private List<com.shadowpinger.hostservice.dto.ResolveExecutionView> filterAndSortHistory(List<com.shadowpinger.hostservice.dto.ResolveExecutionView> source,
                                                                                             String country,
                                                                                             String sort) {
        String normalizedCountry = normalize(country);
        String normalizedSort = normalize(sort);
        java.util.stream.Stream<com.shadowpinger.hostservice.dto.ResolveExecutionView> stream = source.stream();
        if (normalizedCountry != null) {
            stream = stream.filter(item -> matchesCountry(item.resolvedIpv4PreferredRegion(), null, normalizedCountry)
                    || matchesCountry(item.resolvedIpv6PreferredRegion(), null, normalizedCountry));
        }
        java.util.Comparator<com.shadowpinger.hostservice.dto.ResolveExecutionView> comparator = switch (normalizedSort == null ? "date_desc" : normalizedSort) {
            case "country_asc" -> java.util.Comparator.comparing(item -> firstNonBlank(item.resolvedIpv4PreferredRegion(), item.resolvedIpv6PreferredRegion()), java.util.Comparator.nullsLast(String::compareToIgnoreCase));
            case "country_desc" -> java.util.Comparator.comparing((com.shadowpinger.hostservice.dto.ResolveExecutionView item) -> firstNonBlank(item.resolvedIpv4PreferredRegion(), item.resolvedIpv6PreferredRegion()), java.util.Comparator.nullsLast(String::compareToIgnoreCase)).reversed();
            case "asn_asc" -> java.util.Comparator.comparing(com.shadowpinger.hostservice.dto.ResolveExecutionView::asn, java.util.Comparator.nullsLast(String::compareToIgnoreCase));
            case "date_asc" -> java.util.Comparator.comparing(com.shadowpinger.hostservice.dto.ResolveExecutionView::executedAt, java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder()));
            default -> java.util.Comparator.comparing(com.shadowpinger.hostservice.dto.ResolveExecutionView::executedAt, java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder()));
        };
        return stream.sorted(comparator).toList();
    }

    private boolean matchesCountry(String code, String name, String filter) {
        return containsIgnoreCase(code, filter) || containsIgnoreCase(name, filter);
    }

    private boolean matchesSubnetPreset(com.shadowpinger.hostservice.dto.SubnetAggregateView item, String preset) {
        return switch (preset.toLowerCase(java.util.Locale.ROOT)) {
            case "only_us" -> item.countryStats().size() == 1 && containsIgnoreCase(topCountryCode(item), "us");
            case "only_de" -> item.countryStats().size() == 1 && containsIgnoreCase(topCountryCode(item), "de");
            case "mismatch_regions" -> item.countryStats().stream()
                    .map(com.shadowpinger.hostservice.dto.SubnetCountryStatView::countryCode)
                    .filter(code -> code != null && !code.isBlank())
                    .distinct()
                    .count() > 1;
            default -> true;
        };
    }

    private boolean matchesAsnScanPreset(AsnScanSubnetAnalyticsView item, String preset) {
        return switch (preset.toLowerCase(java.util.Locale.ROOT)) {
            case "only_us" -> item.distinctCountryCount() <= 1 && containsIgnoreCase(item.topCountry(), "us");
            case "only_de" -> item.distinctCountryCount() <= 1 && containsIgnoreCase(item.topCountry(), "de");
            case "mismatch_regions" -> item.distinctCountryCount() > 1;
            default -> true;
        };
    }

    private boolean containsIgnoreCase(String source, String part) {
        return source != null && part != null && source.toLowerCase(java.util.Locale.ROOT).contains(part.toLowerCase(java.util.Locale.ROOT));
    }

    private String topCountryCode(com.shadowpinger.hostservice.dto.SubnetAggregateView item) {
        return item.countryStats().isEmpty() ? null : item.countryStats().getFirst().countryCode();
    }

    private String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        return second;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private List<com.shadowpinger.hostservice.dto.AsnScanExecutionView> sortRecentAsnScans(List<com.shadowpinger.hostservice.dto.AsnScanExecutionView> source,
                                                                                             String sort) {
        String normalizedSort = normalize(sort);
        java.util.Comparator<com.shadowpinger.hostservice.dto.AsnScanExecutionView> comparator = switch (normalizedSort == null ? "started_desc" : normalizedSort) {
            case "started_asc" -> java.util.Comparator.comparing(com.shadowpinger.hostservice.dto.AsnScanExecutionView::startedAt, java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder()));
            case "prefix_desc" -> java.util.Comparator.comparingInt(com.shadowpinger.hostservice.dto.AsnScanExecutionView::prefixCount).reversed();
            case "reachable_desc" -> java.util.Comparator.comparingInt(com.shadowpinger.hostservice.dto.AsnScanExecutionView::reachableCount).reversed();
            case "asn_asc" -> java.util.Comparator.comparing(com.shadowpinger.hostservice.dto.AsnScanExecutionView::asn, java.util.Comparator.nullsLast(String::compareToIgnoreCase));
            default -> java.util.Comparator.comparing(com.shadowpinger.hostservice.dto.AsnScanExecutionView::startedAt, java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder()));
        };
        return source.stream().sorted(comparator).toList();
    }

    private TargetIpLookupRequest toRequest(AdminResolveForm form) {
        return new TargetIpLookupRequest(
                form.getTargetIp(),
                ProviderGroup.valueOf(form.getGroup()),
                form.getTimeoutSeconds(),
                form.getProxy(),
                form.getNetworkInterface(),
                form.isIncludeStats(),
                form.isIncludeAsn(),
                form.isIncludeRaw()
        );
    }

    private TargetIpLookupRequest toRequest(AdminBulkResolveForm form, String targetIp) {
        return new TargetIpLookupRequest(
                targetIp,
                ProviderGroup.valueOf(form.getGroup()),
                form.getTimeoutSeconds(),
                form.getProxy(),
                form.getNetworkInterface(),
                form.isIncludeStats(),
                form.isIncludeAsn(),
                form.isIncludeRaw()
        );
    }

    private AsnScanRequest toRequest(AdminAsnScanForm form) {
        return new AsnScanRequest(
                form.getAsn(),
                ProviderGroup.valueOf(form.getGroup()),
                form.getTimeoutSeconds(),
                form.getPingTimeoutMillis(),
                form.getMaxPrefixes(),
                form.getProxy(),
                form.getNetworkInterface(),
                form.isIncludeStats(),
                form.isIncludeAsn(),
                form.isIncludeRaw()
        );
    }

    private Map<String, Long> asnDistribution() {
        Map<String, Long> map = new LinkedHashMap<>();
        observationQueryService.getSubnetAggregates()
                .forEach(item -> map.merge(item.asn(), item.observationCount(), Long::sum));
        return map;
    }

    private Map<String, Long> countryDistribution() {
        Map<String, Long> map = new LinkedHashMap<>();
        observationQueryService.getSubnetAggregates()
                .forEach(item -> item.countryStats()
                        .forEach(country -> map.merge(country.countryCode() + " " + country.countryName(), country.hitCount(), Long::sum)));
        return map;
    }

    private String decodeSubnet(String token) {
        return decodeValue(token);
    }

    private String decodeValue(String token) {
        return new String(Base64.getUrlDecoder().decode(token), StandardCharsets.UTF_8);
    }

    private List<String> parseTargets(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return java.util.Arrays.stream(value.split("[\\r\\n,;\\s]+"))
                .map(String::trim)
                .filter(item -> !item.isBlank())
                .toList();
    }
}
