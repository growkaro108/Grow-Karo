package com.growkaro.backend.common;

import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.growkaro.backend.entity.UserScheme;

import jakarta.persistence.PostPersist;
import jakarta.persistence.PostRemove;
import jakarta.persistence.PostUpdate;
import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
public class UserSchemeCacheInvalidationListener {
    private static final String HOME_GRAPH_CACHE = "homeGraph";

    private final ApplicationEventPublisher eventPublisher;
    private final CacheManager cacheManager;

    public UserSchemeCacheInvalidationListener(
            ApplicationEventPublisher eventPublisher,
            CacheManager cacheManager) {
        this.eventPublisher = eventPublisher;
        this.cacheManager = cacheManager;
    }

    @PostPersist
    public void publishEventsWhenCreated(UserScheme userScheme) {
        if (Boolean.TRUE.equals(userScheme.getIsApproved())) {
            publishInvalidation(userScheme);
        }
        publishTaskSync(userScheme);
    }

    @PostRemove
    public void publishInvalidationWhenIncluded(UserScheme userScheme) {
        if (Boolean.TRUE.equals(userScheme.getIsApproved())) {
            publishInvalidation(userScheme);
        }
    }

    private void publishTaskSync(UserScheme userScheme) {
        eventPublisher.publishEvent(new UserSchemeTaskSyncEvent(userScheme.getUserSchemeId()));
    }

    @PostUpdate
    public void publishInvalidationWhenGraphValuesChange(UserScheme userScheme) {
        publishTaskSync(userScheme);
        if (userScheme.homeGraphValuesChanged()) {
            publishInvalidation(userScheme);
        }
    }

    private void publishInvalidation(UserScheme userScheme) {
        eventPublisher.publishEvent(new UserSchemeChangedEvent(userScheme.getUserSchemeId()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void evictHomeGraph(UserSchemeChangedEvent event) {
        Cache cache = cacheManager.getCache(HOME_GRAPH_CACHE);
        if (cache == null) {
            log.error("Cannot invalidate {} cache after UserScheme {} changed: cache is not configured",
                    HOME_GRAPH_CACHE, event.userSchemeId());
            return;
        }

        try {
            cache.clear();
        } catch (RuntimeException e) {
            log.error("Failed to invalidate {} cache after UserScheme {} changed",
                    HOME_GRAPH_CACHE, event.userSchemeId(), e);
        }
    }
}

record UserSchemeChangedEvent(String userSchemeId) {
}
