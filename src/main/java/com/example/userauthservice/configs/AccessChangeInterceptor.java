package com.example.userauthservice.configs;

import com.example.userauthservice.models.Role;
import com.example.userauthservice.models.User;
import com.example.userauthservice.services.SessionCache;
import lombok.RequiredArgsConstructor;
import org.hibernate.Interceptor;
import org.hibernate.cfg.AvailableSettings;
import org.hibernate.collection.spi.PersistentCollection;
import org.hibernate.type.Type;
import org.springframework.boot.autoconfigure.orm.jpa.HibernatePropertiesCustomizer;
import org.springframework.stereotype.Component;

import java.util.Map;

// Hibernate tracks role membership separately from changes to the User row.
@Component
@RequiredArgsConstructor
public class AccessChangeInterceptor implements Interceptor, HibernatePropertiesCustomizer {
    private final SessionCache cache;

    @Override
    public void customize(Map<String, Object> properties) {
        properties.put(AvailableSettings.INTERCEPTOR, this);
    }

    @Override
    public boolean onFlushDirty(Object entity, Object id, Object[] current, Object[] previous,
                                String[] names, Type[] types) {
        invalidate(entity);
        return false;
    }

    @Override
    public void onDelete(Object entity, Object id, Object[] state, String[] names, Type[] types) {
        invalidate(entity);
    }

    private void invalidate(Object entity) {
        if (entity instanceof User user) cache.invalidateUser(user.getId());
        if (entity instanceof Role) cache.invalidateRoles();
    }

    @Override
    public void onCollectionUpdate(Object collection, Object key) {
        if (collection instanceof PersistentCollection<?> persistent
                && persistent.getOwner() instanceof User user) {
            cache.invalidateUser(user.getId());
        }
    }

    @Override
    public void onCollectionRemove(Object collection, Object key) {
        onCollectionUpdate(collection, key);
    }

    @Override
    public void onCollectionRecreate(Object collection, Object key) {
        onCollectionUpdate(collection, key);
    }
}
