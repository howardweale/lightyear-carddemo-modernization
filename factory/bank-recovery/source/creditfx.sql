-- Oracle PL/SQL target interface for CREDITFX, invoked for a W item.
-- p_id is the durable business key. Caller commits before replying.
CREATE TABLE remote_posting (
  request_id NUMBER(6) PRIMARY KEY,
  disposition CHAR(1) NOT NULL CHECK (disposition IN ('S','V')),
  paid NUMBER(7) NOT NULL CHECK (paid >= 0)
);
CREATE TABLE receiver (
  request_id NUMBER(6) PRIMARY KEY, available NUMBER(9) NOT NULL
);
CREATE OR REPLACE PROCEDURE creditfx (
  p_id IN NUMBER, p_principal IN NUMBER, p_fault IN CHAR,
  p_rc OUT CHAR, p_writer OUT CHAR, p_receipt IN OUT CHAR,
  p_ref IN OUT NUMBER, p_paid IN OUT NUMBER, p_remote IN OUT NUMBER
) IS
  v_kind CHAR(1);
  v_paid NUMBER(7);
  v_balance NUMBER(9);
BEGIN
  p_writer := 'X';
  IF p_fault = 'T' THEN p_rc := 'TIME'; RETURN; END IF;
  SAVEPOINT credit_start;
  v_kind := CASE WHEN p_fault = 'V' THEN 'V' ELSE 'S' END;
  v_paid := CASE WHEN v_kind = 'V' THEN 0 ELSE p_principal END;
  INSERT INTO remote_posting VALUES (p_id, v_kind, v_paid);
  UPDATE receiver SET available = available + v_paid
    WHERE request_id = p_id RETURNING available INTO v_balance;
  IF SQL%ROWCOUNT <> 1 THEN
    ROLLBACK TO credit_start;
    RAISE_APPLICATION_ERROR(-20001, 'Receiver missing');
  END IF;
  p_receipt := v_kind;
  p_ref := p_id;
  p_paid := v_paid;
  p_remote := v_balance;
  p_rc := CASE WHEN v_kind = 'V' THEN 'DECL' ELSE 'SEND' END;
  p_writer := 'O';
EXCEPTION
  WHEN DUP_VAL_ON_INDEX THEN
    ROLLBACK TO credit_start;
    -- Another writer won after the snapshot. Discard the snapshot
    -- and acquire the durable receipt before invoking the program again.
    RAISE_APPLICATION_ERROR(-20002, 'Refresh receipt');
  WHEN OTHERS THEN
    ROLLBACK TO credit_start;
    RAISE;
END;
/
