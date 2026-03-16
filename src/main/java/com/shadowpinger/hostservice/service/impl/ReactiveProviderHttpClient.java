package com.shadowpinger.hostservice.service.impl;

import com.shadowpinger.hostservice.model.AddressFamily;
import com.shadowpinger.hostservice.model.LookupStatus;
import com.shadowpinger.hostservice.model.ProviderExecutionOutcome;
import com.shadowpinger.hostservice.service.ProviderHttpClient;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.netty.channel.ChannelOption;
import io.netty.handler.proxy.ProxyConnectException;
import io.netty.resolver.DefaultAddressResolverGroup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ExchangeStrategies;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;
import reactor.netty.transport.ProxyProvider;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.time.Duration;
import java.util.Enumeration;

@Component
public class ReactiveProviderHttpClient implements ProviderHttpClient {

    private static final Logger log = LoggerFactory.getLogger(ReactiveProviderHttpClient.class);

    private final MeterRegistry meterRegistry;

    public ReactiveProviderHttpClient(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    @Override
    public ProviderExecutionOutcome execute(Request request) {
        ProviderExecutionOutcome last = ProviderExecutionOutcome.na("empty_response", null);
        int maxAttempts = Math.max(request.retries(), 0) + 1;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            Timer.Sample sample = Timer.start(meterRegistry);
            try {
                WebClient client = WebClient.builder()
                        .clientConnector(new ReactorClientHttpConnector(buildHttpClient(request)))
                        .exchangeStrategies(ExchangeStrategies.builder()
                                .codecs(cfg -> cfg.defaultCodecs().maxInMemorySize(512 * 1024))
                                .build())
                        .build();

                WebClient.RequestBodySpec requestSpec = client.method(request.method())
                        .uri(request.url())
                        .headers(headers -> headers.addAll(request.headers()));
                String body = (requiresBody(request.method()) && request.body() != null
                        ? requestSpec.bodyValue(request.body())
                        : requestSpec)
                        .retrieve()
                        .onStatus(status -> status.value() == 403 || status.value() == 429,
                                response -> response.bodyToMono(String.class).flatMap(raw -> Mono.error(new NonFatalStatusException(statusCodeKey(response.statusCode().value()), raw))))
                        .bodyToMono(String.class)
                        .block(request.timeout());

                sample.stop(timer(request.providerId(), "success"));
                meterRegistry.counter("ip_region_provider_requests_total", "provider", request.providerId(), "status", "success").increment();
                return body == null || body.isBlank()
                        ? ProviderExecutionOutcome.na("empty_response", null)
                        : new ProviderExecutionOutcome(body, LookupStatus.SUCCESS, null, body);
            } catch (NonFatalStatusException exception) {
                sample.stop(timer(request.providerId(), exception.reason()));
                meterRegistry.counter("ip_region_provider_requests_total", "provider", request.providerId(), "status", exception.reason()).increment();
                return ProviderExecutionOutcome.na(exception.reason(), exception.rawResponse());
            } catch (Exception exception) {
                sample.stop(timer(request.providerId(), classify(exception)));
                meterRegistry.counter("ip_region_provider_requests_total", "provider", request.providerId(), "status", classify(exception)).increment();
                last = ProviderExecutionOutcome.na(classify(exception), null);
                log.warn("provider_http_failure provider={} url={} attempt={} reason={}",
                        request.providerId(), request.url(), attempt, exception.toString());
            }
        }
        return last;
    }

    private HttpClient buildHttpClient(Request request) {
        HttpClient client = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, Math.toIntExact(request.timeout().toMillis()))
                .responseTimeout(request.timeout())
                .resolver(DefaultAddressResolverGroup.INSTANCE)
                .followRedirect(true);

        if (request.proxy() != null) {
            String[] parts = request.proxy().split(":");
            if (parts.length == 2) {
                client = client.proxy(proxy -> proxy.type(ProxyProvider.Proxy.SOCKS5).host(parts[0]).port(Integer.parseInt(parts[1])));
            }
        }

        if (request.networkInterface() != null) {
            InetAddress bindAddress = resolveBindAddress(request.networkInterface(), request.family());
            if (bindAddress != null) {
                client = client.bindAddress(() -> new InetSocketAddress(bindAddress, 0));
            }
        }
        return client;
    }

    private InetAddress resolveBindAddress(String interfaceName, AddressFamily family) {
        try {
            NetworkInterface networkInterface = NetworkInterface.getByName(interfaceName);
            if (networkInterface == null) {
                return null;
            }
            Enumeration<InetAddress> addresses = networkInterface.getInetAddresses();
            while (addresses.hasMoreElements()) {
                InetAddress address = addresses.nextElement();
                if (family == AddressFamily.IPV6 && address instanceof Inet6Address) {
                    return address;
                }
                if (family == AddressFamily.IPV4 && !(address instanceof Inet6Address)) {
                    return address;
                }
            }
            return null;
        } catch (SocketException ignored) {
            return null;
        }
    }

    private Timer timer(String provider, String status) {
        return Timer.builder("ip_region_provider_latency")
                .tag("provider", provider)
                .tag("status", status)
                .register(meterRegistry);
    }

    private String classify(Exception exception) {
        String name = exception.getClass().getSimpleName().toLowerCase();
        String message = exception.getMessage() == null ? "" : exception.getMessage().toLowerCase();
        if (exception instanceof ProxyConnectException) {
            return "proxy_error";
        }
        if (name.contains("timeout") || message.contains("timeout")) {
            return "timeout";
        }
        return "error";
    }

    private static String statusCodeKey(int status) {
        return switch (status) {
            case 403 -> "forbidden";
            case 429 -> "rate_limited";
            default -> "http_" + status;
        };
    }

    private boolean requiresBody(HttpMethod method) {
        return method == HttpMethod.POST || method == HttpMethod.PUT || method == HttpMethod.PATCH;
    }

    private static final class NonFatalStatusException extends RuntimeException {
        private final String reason;
        private final String rawResponse;

        private NonFatalStatusException(String reason, String rawResponse) {
            this.reason = reason;
            this.rawResponse = rawResponse;
        }

        String reason() {
            return reason;
        }

        String rawResponse() {
            return rawResponse;
        }
    }
}
