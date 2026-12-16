package com.growkaro.backend.common;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.context.ApplicationEventPublisher;

import com.growkaro.backend.entity.UserScheme;

class UserSchemeCacheInvalidationListenerTest {

    @Test
    void publishesAnInvalidationEventWhenAUserSchemeChanges() {
        ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
        UserSchemeCacheInvalidationListener listener = new UserSchemeCacheInvalidationListener(
                eventPublisher, mock(CacheManager.class));
        UserScheme userScheme = new UserScheme();
        userScheme.setUserSchemeId("scheme-123");
        userScheme.setIsApproved(true);

        listener.publishInvalidationWhenIncluded(userScheme);

        verify(eventPublisher).publishEvent(new UserSchemeChangedEvent("scheme-123"));
    }

    @Test
    void publishesTaskSyncEventsForNewUserSchemes() {
        ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
        UserSchemeCacheInvalidationListener listener = new UserSchemeCacheInvalidationListener(
                eventPublisher, mock(CacheManager.class));
        UserScheme userScheme = new UserScheme();
        userScheme.setUserSchemeId("scheme-123");

        listener.publishEventsWhenCreated(userScheme);

        verify(eventPublisher).publishEvent(new UserSchemeTaskSyncEvent("scheme-123"));
    }

    @Test
    void publishesTaskSyncEventsForUpdatedUserSchemes() {
        ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
        UserSchemeCacheInvalidationListener listener = new UserSchemeCacheInvalidationListener(
                eventPublisher, mock(CacheManager.class));
        UserScheme userScheme = new UserScheme();
        userScheme.setUserSchemeId("scheme-123");

        listener.publishInvalidationWhenGraphValuesChange(userScheme);

        verify(eventPublisher).publishEvent(new UserSchemeTaskSyncEvent("scheme-123"));
    }

    @Test
    void clearsTheHomeGraphCacheAfterReceivingACommittedChange() {
        CacheManager cacheManager = mock(CacheManager.class);
        Cache cache = mock(Cache.class);
        when(cacheManager.getCache("homeGraph")).thenReturn(cache);
        UserSchemeCacheInvalidationListener listener = new UserSchemeCacheInvalidationListener(
                mock(ApplicationEventPublisher.class), cacheManager);

        listener.evictHomeGraph(new UserSchemeChangedEvent("scheme-123"));

        verify(cache).clear();
    }
}
