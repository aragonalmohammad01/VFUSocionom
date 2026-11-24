package se.ateaapps.hig.vfuportal.web.model;

/**
 * Datahållare för admin
 *
 *  @author Wissam Rashed
 *  @author Rawand Alkilani
 *  @author Abdulkadir Hassan Bisri
 *  @version 3.0
 *  Created on 2021/11/09
 */
public class Admin implements Role{

    private String email;
    private String name;
    private String hashedPassword;

    public Admin(String email, String name, String hashedPassword) {
        this.email = email;
        this.name = name;
        this.hashedPassword = hashedPassword;
    }

    public String getEmail() {
        return email;
    }

    public String getName() {
        return name;
    }

    public String getHashedPassword() {
        return hashedPassword;
    }

}
