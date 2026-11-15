package com.example.userservice.config;

import com.example.userservice.exception.DaoException;
import org.hibernate.SessionFactory;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.Map;

public class HibernateUtil {

    private static final Logger log = LoggerFactory.getLogger(HibernateUtil.class);

    private static volatile SessionFactory sessionFactory;

    private HibernateUtil() {
    }

    public static SessionFactory getSessionFactory() {
        if (sessionFactory == null) {
            synchronized (HibernateUtil.class) {
                if (sessionFactory == null) {
                    sessionFactory = buildSessionFactory(Map.of());
                }
            }
        }
        return sessionFactory;
    }

    // Перенастройка на тестовую базу (используется в интеграционных тестах)
    public static void reconfigure(String jdbcUrl, String username, String password) {
        shutdown();
        sessionFactory = buildSessionFactory(Map.of(
                "hibernate.connection.url", jdbcUrl,
                "hibernate.connection.username", username,
                "hibernate.connection.password", password
        ));
    }

    public static void shutdown() {
        if (sessionFactory != null) {
            sessionFactory.close();
            sessionFactory = null;
        }
    }

    private static SessionFactory buildSessionFactory(Map<String, String> overrides) {
        try {
            StandardServiceRegistryBuilder builder = new StandardServiceRegistryBuilder()
                    .configure("hibernate.cfg.xml");
            overrides.forEach(builder::applySetting);
            return new MetadataSources(builder.build())
                    .buildMetadata()
                    .buildSessionFactory();
        } catch (Exception e) {
            log.error("Не удалось создать SessionFactory: {}", e.getMessage(), e);
            throw new DaoException("Ошибка инициализации Hibernate. Проверьте настройки подключения.", e);
        }
    }
}
