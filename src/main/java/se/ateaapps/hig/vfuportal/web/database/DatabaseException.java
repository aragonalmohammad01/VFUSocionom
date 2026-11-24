package se.ateaapps.hig.vfuportal.web.database;

/**
 * Databasexception
 */
public class DatabaseException extends Exception {

    public DatabaseException(String s) {
        super(s);
    }

    public DatabaseException(String s, Throwable throwable) {
        super(s, throwable);
    }

}
