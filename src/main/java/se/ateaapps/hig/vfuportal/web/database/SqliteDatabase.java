package se.ateaapps.hig.vfuportal.web.database;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;
import org.sqlite.SQLiteConfig;
import se.ateaapps.hig.vfuportal.web.config.DatabaseConfig;

import java.util.Properties;

/**
 * Hanterar och delar ut implementationer av olika databashantering
 */
@Repository
public class SqliteDatabase implements Database {
    private Properties sqLiteConfig;
    private final DatabaseConfig config;
    private DatabaseSelector dbSelector;
    private DatabaseInserter dbInserter;
    private DatabaseDeleter dbDeleter;

    @Autowired
    public SqliteDatabase(DatabaseConfig config) {
        this.config = config;
        initSqLiteConfig();
        new DDL(config.getConnectionString(), sqLiteConfig).createTablesIfNotExists();
    }

    private void initSqLiteConfig() {
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        sqLiteConfig = config.toProperties();
    }


    @Override
    public DatabaseSelector getSelector() {
        if (dbSelector == null) {
            dbSelector = new SelectDbContent(config.getConnectionString(), sqLiteConfig);
        }
        return dbSelector;
    }

    @Override
    public DatabaseInserter getInserter() {
        if (dbInserter == null) {
            dbInserter = new InsertDbContent(config.getConnectionString(), sqLiteConfig, this);
        }
        return dbInserter;
    }

    @Override
    public DatabaseDeleter getDeleter() {
        if (dbDeleter == null) {
            dbDeleter = new DeleteDbContent(config.getConnectionString(), sqLiteConfig, this);
        }
        return dbDeleter;
    }

}
