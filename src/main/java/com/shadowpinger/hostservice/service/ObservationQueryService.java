package com.shadowpinger.hostservice.service;

import com.shadowpinger.hostservice.dto.IpObservationView;
import com.shadowpinger.hostservice.dto.IpAddressAnalyticsView;
import com.shadowpinger.hostservice.dto.ResolveExecutionView;
import com.shadowpinger.hostservice.dto.SubnetDetailView;
import com.shadowpinger.hostservice.dto.SubnetAggregateView;

import java.util.List;

public interface ObservationQueryService {

    List<SubnetAggregateView> getSubnetAggregates();

    List<IpObservationView> getRecentObservations();

    List<SubnetAggregateView> searchSubnetAggregates(String asn, String subnet, String ip);

    List<IpObservationView> searchObservations(String asn, String subnet, String ip);

    List<ResolveExecutionView> getResolveHistory();

    List<ResolveExecutionView> searchResolveHistory(String asn, String subnet);

    SubnetDetailView getSubnetDetail(String asn, String subnet);

    IpAddressAnalyticsView getIpAnalytics(String ip);
}
