package com.ducky.booking.dao;

import java.sql.*;
import java.util.Map;

public final class PasswordResetDao {
  // UPSERT locks the bucket row, so limits hold across concurrent requests and app instances.
  public boolean allow(Connection c, String key, int limit, int cooldownSeconds) throws SQLException {
    Map<String, Object> row = Sql.one(c, """
        INSERT INTO password_reset_limits(bucket_key, window_start, requests, last_request)
        VALUES (?, clock_timestamp(), 1, clock_timestamp())
        ON CONFLICT (bucket_key) DO UPDATE SET
          requests = CASE WHEN password_reset_limits.window_start <= clock_timestamp() - interval '1 hour'
                          THEN 1 ELSE password_reset_limits.requests + 1 END,
          window_start = CASE WHEN password_reset_limits.window_start <= clock_timestamp() - interval '1 hour'
                              THEN clock_timestamp() ELSE password_reset_limits.window_start END,
          last_request = clock_timestamp()
        WHERE (password_reset_limits.window_start <= clock_timestamp() - interval '1 hour'
               OR password_reset_limits.requests < ?)
          AND password_reset_limits.last_request <= clock_timestamp() - (? * interval '1 second')
        RETURNING bucket_key
        """, key, limit, cooldownSeconds);
    return row != null;
  }

  public void issue(Connection c, String account, String challenge, String hash) throws SQLException {
    Sql.update(c, """
        INSERT INTO password_resets(account_id, challenge_id, code_hash, expires_at)
        VALUES (?, ?, ?, clock_timestamp() + interval '10 minutes')
        ON CONFLICT (account_id) DO UPDATE SET challenge_id=EXCLUDED.challenge_id,
          code_hash=EXCLUDED.code_hash, expires_at=EXCLUDED.expires_at, attempts=0,
          grant_hash=NULL, grant_expires_at=NULL
        """, account, challenge, hash);
  }

  public String accountFor(Connection c, String challenge) throws SQLException {
    var row = Sql.one(c, "SELECT account_id FROM password_resets WHERE challenge_id=?", challenge);
    return row == null ? null : (String) row.get("accountId");
  }

  public Map<String, Object> lock(Connection c, String challenge) throws SQLException {
    return Sql.one(c, """
        SELECT *, expires_at > clock_timestamp() AS code_alive,
          grant_expires_at > clock_timestamp() AS grant_alive
        FROM password_resets WHERE challenge_id=? FOR UPDATE
        """, challenge);
  }

  public void attempt(Connection c, String challenge) throws SQLException {
    Sql.update(c, "UPDATE password_resets SET attempts=attempts+1 WHERE challenge_id=?", challenge);
  }

  public void authorize(Connection c, String challenge, String grantHash) throws SQLException {
    Sql.update(c, """
        UPDATE password_resets SET code_hash=NULL, grant_hash=?,
          grant_expires_at=clock_timestamp() + interval '5 minutes' WHERE challenge_id=?
        """, grantHash, challenge);
  }

  public void consume(Connection c, String account) throws SQLException {
    Sql.update(c, "DELETE FROM password_resets WHERE account_id=?", account);
  }
}
