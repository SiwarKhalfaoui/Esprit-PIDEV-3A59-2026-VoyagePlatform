package tn.esprit.services;

import java.sql.SQLException;
import java.util.List;

/**
 * Contract every service must implement.
 */
public interface IService<T> {
    void    create(T t)      throws SQLException;
    void    update(T t)      throws SQLException;
    void    delete(int id)   throws SQLException;
    T       findById(int id) throws SQLException;
    List<T> findAll()        throws SQLException;
}