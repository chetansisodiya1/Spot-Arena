package com.papermarket.configuration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@ConfigurationProperties(prefix = "app")
public class AppProperties {
    private String nodeEnv = "";
    private Cors cors = new Cors();
    private Auth auth = new Auth();
    private Features features = new Features();
    private Market market = new Market();
    private Trading trading = new Trading();

    public String getNodeEnv() {
        return nodeEnv;
    }

    public void setNodeEnv(String nodeEnv) {
        this.nodeEnv = nodeEnv;
    }

    public Cors getCors() {
        return cors;
    }

    public void setCors(Cors cors) {
        this.cors = cors;
    }

    public Auth getAuth() {
        return auth;
    }

    public void setAuth(Auth auth) {
        this.auth = auth;
    }

    public Features getFeatures() {
        return features;
    }

    public void setFeatures(Features features) {
        this.features = features;
    }

    public Market getMarket() {
        return market;
    }

    public void setMarket(Market market) {
        this.market = market;
    }

    public Trading getTrading() {
        return trading;
    }

    public void setTrading(Trading trading) {
        this.trading = trading;
    }

    public static class Cors {
        private String origins = "http://localhost:3000";

        public String getOrigins() {
            return origins;
        }

        public void setOrigins(String origins) {
            this.origins = origins;
        }
    }

    public static class Auth {
        private String googleClientId = "";
        private String jwtSecret = "";
        private String jwtIssuer = "papermarket";
        private String jwtAudience = "papermarket-web";
        private long jwtTtlSeconds = 604_800;
        private boolean devBypass = false;
        private String devUserId = "dev-user";

        public String getGoogleClientId() {
            return googleClientId;
        }

        public void setGoogleClientId(String googleClientId) {
            this.googleClientId = googleClientId;
        }

        public String getJwtSecret() {
            return jwtSecret;
        }

        public void setJwtSecret(String jwtSecret) {
            this.jwtSecret = jwtSecret;
        }

        public String getJwtIssuer() {
            return jwtIssuer;
        }

        public void setJwtIssuer(String jwtIssuer) {
            this.jwtIssuer = jwtIssuer;
        }

        public String getJwtAudience() {
            return jwtAudience;
        }

        public void setJwtAudience(String jwtAudience) {
            this.jwtAudience = jwtAudience;
        }

        public long getJwtTtlSeconds() {
            return jwtTtlSeconds;
        }

        public void setJwtTtlSeconds(long jwtTtlSeconds) {
            this.jwtTtlSeconds = jwtTtlSeconds;
        }

        public boolean isDevBypass() {
            return devBypass;
        }

        public void setDevBypass(boolean devBypass) {
            this.devBypass = devBypass;
        }

        public String getDevUserId() {
            return devUserId;
        }

        public void setDevUserId(String devUserId) {
            this.devUserId = devUserId;
        }
    }

    public static class Features {
        private boolean social = false;
        private boolean payments = false;
        private boolean quests = false;

        public boolean isSocial() {
            return social;
        }

        public void setSocial(boolean social) {
            this.social = social;
        }

        public boolean isPayments() {
            return payments;
        }

        public void setPayments(boolean payments) {
            this.payments = payments;
        }

        public boolean isQuests() {
            return quests;
        }

        public void setQuests(boolean quests) {
            this.quests = quests;
        }
    }

    public static class Market {
        private String binanceWs = "wss://stream.binance.com:9443/stream";
        private String binanceRest = "https://api.binance.com";
        private String coinbaseRest = "https://api.exchange.coinbase.com";
        private long tickerPollMs = 3000;
        private long universeRefreshMs = 600000;

        public String getBinanceWs() {
            return binanceWs;
        }

        public void setBinanceWs(String binanceWs) {
            this.binanceWs = binanceWs;
        }

        public String getBinanceRest() {
            return binanceRest;
        }

        public void setBinanceRest(String binanceRest) {
            this.binanceRest = binanceRest;
        }

        public String getCoinbaseRest() {
            return coinbaseRest;
        }

        public void setCoinbaseRest(String coinbaseRest) {
            this.coinbaseRest = coinbaseRest;
        }

        public long getTickerPollMs() {
            return tickerPollMs;
        }

        public void setTickerPollMs(long tickerPollMs) {
            this.tickerPollMs = tickerPollMs;
        }

        public long getUniverseRefreshMs() {
            return universeRefreshMs;
        }

        public void setUniverseRefreshMs(long universeRefreshMs) {
            this.universeRefreshMs = universeRefreshMs;
        }
    }

    public static class Trading {
        private long engineIntervalMs = 1000;
        private BigDecimal startingCash = BigDecimal.valueOf(100);

        public long getEngineIntervalMs() {
            return engineIntervalMs;
        }

        public void setEngineIntervalMs(long engineIntervalMs) {
            this.engineIntervalMs = engineIntervalMs;
        }

        public BigDecimal getStartingCash() {
            return startingCash;
        }

        public void setStartingCash(BigDecimal startingCash) {
            this.startingCash = startingCash;
        }
    }
}
