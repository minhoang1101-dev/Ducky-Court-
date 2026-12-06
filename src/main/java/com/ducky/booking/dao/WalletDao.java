package com.ducky.booking.dao;

import java.sql.*;
import java.util.*;

public final class WalletDao {
  public Map<String, Object> get(Connection c, String uid, boolean lock) throws SQLException {
    return Sql.one(
        c,
        "SELECT balance,reserved,balance-reserved AS available FROM wallets WHERE account_id=?"
            + (lock ? " FOR UPDATE" : ""),
        uid);
  }

  public void change(Connection c, String uid, long balance, long reserved) throws SQLException {
    Sql.update(
        c,
        "UPDATE wallets SET balance=balance+?,reserved=reserved+? WHERE account_id=?",
        balance,
        reserved,
        uid);
  }
}
