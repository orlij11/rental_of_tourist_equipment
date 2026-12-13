package ru.vsu.cs.web;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import org.apache.tomcat.jdbc.pool.PoolProperties;
import ru.vsu.cs.config.DatabaseConfig;
import ru.vsu.cs.config.DatabaseMigrator;
import ru.vsu.cs.factory.ApplicationFactory;
import ru.vsu.cs.repository.jdbc.JdbcWebQueries;

import javax.sql.DataSource;

@WebListener
public final class WebApplicationListener implements ServletContextListener {
    private static final String SERVICES_KEY = ApplicationFactory.Services.class.getName();
    private static final String DATA_SOURCE_KEY = DataSource.class.getName();
    private org.apache.tomcat.jdbc.pool.DataSource pool;

    @Override
    public void contextInitialized(ServletContextEvent event) {
        ServletContext context = event.getServletContext();
        context.getSessionCookieConfig().setSecure(SecurityFilter.secureDeployment());
        context.setAttribute(StaffAccounts.class.getName(), StaffAccounts.load());
        DataSource dataSource = DatabaseConfig.createDataSource();
        if (DatabaseConfig.migrateOnStartup()) {
            DatabaseMigrator.migrate(dataSource);
        }

        PoolProperties properties = new PoolProperties();
        properties.setDataSource(dataSource);
        properties.setInitialSize(0);
        properties.setMinIdle(0);
        int maxConnections = 12;
        properties.setMaxActive(maxConnections);
        properties.setMaxIdle(maxConnections);
        properties.setMaxWait(3000);
        properties.setTestOnBorrow(true);
        properties.setValidationInterval(0);
        properties.setValidationQuery("SELECT 1");
        properties.setValidationQueryTimeout(2);
        pool = new org.apache.tomcat.jdbc.pool.DataSource(properties);
        context.setAttribute(DATA_SOURCE_KEY, pool);
        context.setAttribute(SERVICES_KEY, ApplicationFactory.createServices(pool));
        context.setAttribute(JdbcWebQueries.class.getName(), new JdbcWebQueries(pool));
        context.setAttribute(RequestMetrics.class.getName(), new RequestMetrics());
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        if (pool != null) {
            pool.close();
        }
    }

    static DataSource dataSource(ServletContext context) {
        return (DataSource) context.getAttribute(DATA_SOURCE_KEY);
    }

    static JdbcWebQueries queries(ServletContext context) {
        return (JdbcWebQueries) context.getAttribute(JdbcWebQueries.class.getName());
    }
    static ApplicationFactory.Services services(ServletContext context) {
        return (ApplicationFactory.Services) context.getAttribute(SERVICES_KEY);
    }
}
