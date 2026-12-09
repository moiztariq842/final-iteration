package edu.persianlearningapp.dataaccesslayer;

import java.io.FileInputStream;
import java.util.Properties;

/**
 * ABSTRACT FACTORY + SINGLETON - chooses the concrete DAO factory from configuration.
 *
 * getInstance() reads the key "dal.factory" from config.properties, for example
 *     dal.factory=edu.persianlearningapp.dataaccesslayer.MySQLDAOFactory
 * and creates that factory with reflection the first time it is called (at startup).
 * To use another data source, write a new factory, put its class name in
 * config.properties and restart - no code is changed or recompiled.
 *
 * Concrete factories (MySQLDAOFactory, ...) extend this class.
 */
public abstract class AbstractDAOFactory implements IDAOFactory {

    private static final String CONFIG_FILE = "config.properties";
    private static final String FACTORY_KEY = "dal.factory";

    private static IDAOFactory instance = null;

    /**
     * @return the one factory selected in config.properties
     * @throws IllegalStateException if the file, the key or the class is missing or invalid
     */
    public static synchronized IDAOFactory getInstance() {
        if (instance == null) {
            String factoryClassName = null;
            try (FileInputStream input = new FileInputStream(CONFIG_FILE)) {
                Properties prop = new Properties();
                prop.load(input);
                factoryClassName = prop.getProperty(FACTORY_KEY);
                if (factoryClassName == null || factoryClassName.trim().isEmpty()) {
                    throw new IllegalStateException("Missing property: " + FACTORY_KEY);
                }

                Class<? extends IDAOFactory> clazz = Class.forName(factoryClassName.trim())
                        .asSubclass(IDAOFactory.class);
                instance = clazz.getDeclaredConstructor().newInstance();
            } catch (Exception e) {
                throw new IllegalStateException("Unable to initialize the DAO factory from "
                        + CONFIG_FILE + " (" + FACTORY_KEY + "=" + factoryClassName + ")", e);
            }
        }
        return instance;
    }
}
