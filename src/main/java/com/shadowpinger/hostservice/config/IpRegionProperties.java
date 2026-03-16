package com.shadowpinger.hostservice.config;

import com.shadowpinger.hostservice.model.ProviderGroup;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.http.HttpMethod;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@ConfigurationProperties(prefix = "ip-region")
public class IpRegionProperties {

    private String userAgent;
    private Client client = new Client();
    private Asn asn = new Asn();
    private AsnScan asnScan = new AsnScan();
    private Iata iata = new Iata();
    private Storage storage = new Storage();
    private List<String> ipv6OverIpv4Services = new ArrayList<>();
    private Map<String, ProviderDefinition> providers = new LinkedHashMap<>();

    public String getUserAgent() {
        return userAgent;
    }

    public void setUserAgent(String userAgent) {
        this.userAgent = userAgent;
    }

    public Client getClient() {
        return client;
    }

    public void setClient(Client client) {
        this.client = client;
    }

    public Asn getAsn() {
        return asn;
    }

    public void setAsn(Asn asn) {
        this.asn = asn;
    }

    public Iata getIata() {
        return iata;
    }

    public void setIata(Iata iata) {
        this.iata = iata;
    }

    public AsnScan getAsnScan() {
        return asnScan;
    }

    public void setAsnScan(AsnScan asnScan) {
        this.asnScan = asnScan;
    }

    public Storage getStorage() {
        return storage;
    }

    public void setStorage(Storage storage) {
        this.storage = storage;
    }

    public List<String> getIpv6OverIpv4Services() {
        return ipv6OverIpv4Services;
    }

    public void setIpv6OverIpv4Services(List<String> ipv6OverIpv4Services) {
        this.ipv6OverIpv4Services = ipv6OverIpv4Services;
    }

    public Map<String, ProviderDefinition> getProviders() {
        return providers;
    }

    public void setProviders(Map<String, ProviderDefinition> providers) {
        this.providers = providers;
    }

    public static class Client {
        private Duration connectTimeout = Duration.ofSeconds(3);
        private Duration responseTimeout = Duration.ofSeconds(6);
        private int retries = 1;

        public Duration getConnectTimeout() {
            return connectTimeout;
        }

        public void setConnectTimeout(Duration connectTimeout) {
            this.connectTimeout = connectTimeout;
        }

        public Duration getResponseTimeout() {
            return responseTimeout;
        }

        public void setResponseTimeout(Duration responseTimeout) {
            this.responseTimeout = responseTimeout;
        }

        public int getRetries() {
            return retries;
        }

        public void setRetries(int retries) {
            this.retries = retries;
        }
    }

    public static class Asn {
        private Endpoint primary = new Endpoint();
        private Endpoint backup = new Endpoint();

        public Endpoint getPrimary() {
            return primary;
        }

        public void setPrimary(Endpoint primary) {
            this.primary = primary;
        }

        public Endpoint getBackup() {
            return backup;
        }

        public void setBackup(Endpoint backup) {
            this.backup = backup;
        }
    }

    public static class Iata {
        private String url;
        private String authHeader;
        private String referer;

        public String getUrl() {
            return url;
        }

        public void setUrl(String url) {
            this.url = url;
        }

        public String getAuthHeader() {
            return authHeader;
        }

        public void setAuthHeader(String authHeader) {
            this.authHeader = authHeader;
        }

        public String getReferer() {
            return referer;
        }

        public void setReferer(String referer) {
            this.referer = referer;
        }
    }

    public static class AsnScan {
        private String prefixesUrl = "https://stat.ripe.net/data/announced-prefixes/data.json?resource={asn}";

        public String getPrefixesUrl() {
            return prefixesUrl;
        }

        public void setPrefixesUrl(String prefixesUrl) {
            this.prefixesUrl = prefixesUrl;
        }
    }

    public static class Storage {
        private int ipv4PrefixLength = 24;
        private int ipv6PrefixLength = 48;

        public int getIpv4PrefixLength() {
            return ipv4PrefixLength;
        }

        public void setIpv4PrefixLength(int ipv4PrefixLength) {
            this.ipv4PrefixLength = ipv4PrefixLength;
        }

        public int getIpv6PrefixLength() {
            return ipv6PrefixLength;
        }

        public void setIpv6PrefixLength(int ipv6PrefixLength) {
            this.ipv6PrefixLength = ipv6PrefixLength;
        }
    }

    public static class Endpoint {
        private String url;
        private String asnPath;
        private String asnNamePath;

        public String getUrl() {
            return url;
        }

        public void setUrl(String url) {
            this.url = url;
        }

        public String getAsnPath() {
            return asnPath;
        }

        public void setAsnPath(String asnPath) {
            this.asnPath = asnPath;
        }

        public String getAsnNamePath() {
            return asnNamePath;
        }

        public void setAsnNamePath(String asnNamePath) {
            this.asnNamePath = asnNamePath;
        }
    }

    public static class ProviderDefinition {
        private String service;
        private ProviderGroup group;
        private int order;
        private boolean enabled = true;
        private HttpMethod method = HttpMethod.GET;
        private String url;
        private Map<String, String> headers = new LinkedHashMap<>();
        private String body;
        private ParserType parserType = ParserType.JSON_PATH;
        private String parserExpression;
        private String parserExpressionSecondary;
        private String transportIpVersion;
        private boolean includeInStats = true;
        private boolean targetAware;
        private String publicLookupUrl;
        private String customProviderBean;

        public String getService() {
            return service;
        }

        public void setService(String service) {
            this.service = service;
        }

        public ProviderGroup getGroup() {
            return group;
        }

        public void setGroup(ProviderGroup group) {
            this.group = group;
        }

        public int getOrder() {
            return order;
        }

        public void setOrder(int order) {
            this.order = order;
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public HttpMethod getMethod() {
            return method;
        }

        public void setMethod(HttpMethod method) {
            this.method = method;
        }

        public String getUrl() {
            return url;
        }

        public void setUrl(String url) {
            this.url = url;
        }

        public Map<String, String> getHeaders() {
            return headers;
        }

        public void setHeaders(Map<String, String> headers) {
            this.headers = headers;
        }

        public String getBody() {
            return body;
        }

        public void setBody(String body) {
            this.body = body;
        }

        public ParserType getParserType() {
            return parserType;
        }

        public void setParserType(ParserType parserType) {
            this.parserType = parserType;
        }

        public String getParserExpression() {
            return parserExpression;
        }

        public void setParserExpression(String parserExpression) {
            this.parserExpression = parserExpression;
        }

        public String getParserExpressionSecondary() {
            return parserExpressionSecondary;
        }

        public void setParserExpressionSecondary(String parserExpressionSecondary) {
            this.parserExpressionSecondary = parserExpressionSecondary;
        }

        public String getTransportIpVersion() {
            return transportIpVersion;
        }

        public void setTransportIpVersion(String transportIpVersion) {
            this.transportIpVersion = transportIpVersion;
        }

        public boolean isIncludeInStats() {
            return includeInStats;
        }

        public void setIncludeInStats(boolean includeInStats) {
            this.includeInStats = includeInStats;
        }

        public boolean isTargetAware() {
            return targetAware || containsIpPlaceholder(url) || containsIpPlaceholder(body);
        }

        public void setTargetAware(boolean targetAware) {
            this.targetAware = targetAware;
        }

        public String getCustomProviderBean() {
            return customProviderBean;
        }

        public void setCustomProviderBean(String customProviderBean) {
            this.customProviderBean = customProviderBean;
        }

        public String getPublicLookupUrl() {
            return publicLookupUrl;
        }

        public void setPublicLookupUrl(String publicLookupUrl) {
            this.publicLookupUrl = publicLookupUrl;
        }

        private boolean containsIpPlaceholder(String value) {
            return value != null && value.contains("{ip}");
        }
    }

    public enum ParserType {
        JSON_PATH,
        REGEX,
        KEY_VALUE,
        RAW
    }
}
