package com.ducky.booking.service;

import com.ducky.booking.dao.*;
import java.util.*;

public final class UserService extends ServiceSupport {
  private final JdbcTransactionManager tx;
  private final UserDao dao = new UserDao();

  public UserService(JdbcTransactionManager tx) {
    this.tx = tx;
  }

  public Map<String, Object> get(String id) {
    return tx.read(c -> publicUser(found(dao.find(c, id))));
  }

  public List<Map<String, Object>> search(String query) {
    return tx.read(
        c ->
            dao.search(c, query == null ? "" : query.trim()).stream()
                .map(ServiceSupport::publicUser)
                .toList());
  }
}
